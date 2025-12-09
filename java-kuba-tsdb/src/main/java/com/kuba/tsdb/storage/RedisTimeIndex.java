package com.kuba.tsdb.storage;

import com.kuba.tsdb.config.TSDBConfig;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPool;
import redis.clients.jedis.JedisPoolConfig;

/**
 * Redis-based time index implementation for distributed deployments
 */
public class RedisTimeIndex implements TimeIndex {
    private static final Logger logger = LoggerFactory.getLogger(RedisTimeIndex.class);
    
    private final TSDBConfig config;
    private JedisPool jedisPool;
    
    // Local cache to reduce Redis calls
    private final Map<Long, String> localMetricCache = new ConcurrentHashMap<>();
    private final Map<Long, Map<String, String>> localTagsCache = new ConcurrentHashMap<>();
    
    public RedisTimeIndex(TSDBConfig config) {
        this.config = config;
        
        // Initialize Redis connection pool
        JedisPoolConfig poolConfig = new JedisPoolConfig();
        poolConfig.setMaxTotal(128);
        poolConfig.setMaxIdle(128);
        poolConfig.setMinIdle(16);
        poolConfig.setTestOnBorrow(true);
        poolConfig.setTestOnReturn(true);
        poolConfig.setTestWhileIdle(true);
        
        try {
            String redisUrl = config.getRedisUrl();
            // Parse Redis URL to extract host and port
            String host = "localhost";
            int port = 6379;
            
            if (redisUrl.startsWith("redis://")) {
                String address = redisUrl.substring(8); // Remove "redis://"
                String[] parts = address.split(":");
                if (parts.length >= 1) {
                    host = parts[0];
                    if (parts.length > 1) {
                        try {
                            port = Integer.parseInt(parts[1].split("/")[0]); // Handle database number
                        } catch (NumberFormatException e) {
                            // Use default port
                        }
                    }
                }
            }
            
            this.jedisPool = new JedisPool(poolConfig, host, port);
            
            logger.info("Redis time index initialized with URL: {}", redisUrl);
        } catch (Exception e) {
            logger.error("Error initializing Redis time index: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to initialize RedisTimeIndex", e);
        }
    }
    
    @Override
    public void indexPoint(long seriesId, long timestamp, long indexedValue) {
        try (Jedis jedis = jedisPool.getResource()) {
            // Add to time-based index using sorted set
            String timeIndexKey = "time:" + (timestamp / 3600000L); // Group by hour
            jedis.zadd(timeIndexKey, timestamp, String.valueOf(seriesId));
            
            // Expire the key after retention period
            jedis.expire(timeIndexKey, config.getRetentionDays() * 24 * 3600); // days to seconds
        } catch (Exception e) {
            logger.error("Error indexing point in Redis: {}", e.getMessage(), e);
        }
    }
    
    @Override
    public void registerSeries(long seriesId, String metric, Map<String, String> tags) {
        try (Jedis jedis = jedisPool.getResource()) {
            // Store metric and tags for this series
            String seriesKey = "series:" + seriesId;
            jedis.hset(seriesKey, "metric", metric);
            
            // Store tags
            if (tags != null) {
                for (Map.Entry<String, String> entry : tags.entrySet()) {
                    jedis.hset(seriesKey, "tag:" + entry.getKey(), entry.getValue());
                }
            }
            
            // Add to metric-to-series index
            String metricKey = "metric:" + metric;
            jedis.sadd(metricKey, String.valueOf(seriesId));
            
            // Add to metric+tags index
            if (tags != null) {
                for (Map.Entry<String, String> entry : tags.entrySet()) {
                    String tagKey = "tag:" + metric + ":" + entry.getKey() + "=" + entry.getValue();
                    jedis.sadd(tagKey, String.valueOf(seriesId));
                }
            }
            
            // Cache locally to reduce Redis calls
            localMetricCache.put(seriesId, metric);
            localTagsCache.put(seriesId, tags != null ? new HashMap<>(tags) : new HashMap<>());
            
            logger.debug("Registered series {} for metric '{}' in Redis", seriesId, metric);
        } catch (Exception e) {
            logger.error("Error registering series in Redis: {}", e.getMessage(), e);
        }
    }
    
    @Override
    public List<Long> findSeriesByMetric(String metric) {
        try (Jedis jedis = jedisPool.getResource()) {
            String metricKey = "metric:" + metric;
            Set<String> seriesIds = jedis.smembers(metricKey);
            
            return seriesIds.stream()
                    .map(Long::parseLong)
                    .collect(ArrayList::new, ArrayList::add, ArrayList::addAll);
        } catch (Exception e) {
            logger.error("Error finding series by metric in Redis: {}", e.getMessage(), e);
            return new ArrayList<>();
        }
    }
    
    @Override
    public List<Long> findSeriesByMetricAndTags(String metric, Map<String, String> tags) {
        try (Jedis jedis = jedisPool.getResource()) {
            if (tags == null || tags.isEmpty()) {
                return findSeriesByMetric(metric);
            }
            
            // Get the first tag to start with
            List<String> tagKeys = new ArrayList<>();
            for (Map.Entry<String, String> entry : tags.entrySet()) {
                tagKeys.add("tag:" + metric + ":" + entry.getKey() + "=" + entry.getValue());
            }
            
            if (tagKeys.isEmpty()) {
                return new ArrayList<>();
            }
            
            // Get intersection of all tag sets
            String resultKey = "temp:" + UUID.randomUUID().toString();
            jedis.sinterstore(resultKey, tagKeys.toArray(new String[0]));
            
            // Get the results
            Set<String> seriesIds = jedis.smembers(resultKey);
            
            // Clean up temporary key
            jedis.del(resultKey);
            
            return seriesIds.stream()
                    .map(Long::parseLong)
                    .collect(ArrayList::new, ArrayList::add, ArrayList::addAll);
        } catch (Exception e) {
            logger.error("Error finding series by metric and tags in Redis: {}", e.getMessage(), e);
            return new ArrayList<>();
        }
    }
    
    @Override
    public Map<String, String> getSeriesTags(long seriesId) {
        // Check local cache first
        Map<String, String> cached = localTagsCache.get(seriesId);
        if (cached != null) {
            return new HashMap<>(cached);
        }
        
        try (Jedis jedis = jedisPool.getResource()) {
            String seriesKey = "series:" + seriesId;
            Map<String, String> allFields = jedis.hgetAll(seriesKey);
            
            Map<String, String> tags = new HashMap<>();
            for (Map.Entry<String, String> entry : allFields.entrySet()) {
                if (entry.getKey().startsWith("tag:")) {
                    String tagKey = entry.getKey().substring(4); // Remove "tag:" prefix
                    tags.put(tagKey, entry.getValue());
                }
            }
            
            // Cache for future use
            localTagsCache.put(seriesId, new HashMap<>(tags));
            
            return tags;
        } catch (Exception e) {
            logger.error("Error getting series tags from Redis: {}", e.getMessage(), e);
            return new HashMap<>();
        }
    }
    
    @Override
    public int getSeriesCount() {
        try (Jedis jedis = jedisPool.getResource()) {
            // This is a rough estimate - counting all series keys would be expensive
            Set<String> keys = jedis.keys("series:*");
            return keys != null ? keys.size() : 0;
        } catch (Exception e) {
            logger.error("Error getting series count from Redis: {}", e.getMessage(), e);
            return 0;
        }
    }
    
    @Override
    public void close() {
        if (jedisPool != null) {
            jedisPool.close();
        }
        localMetricCache.clear();
        localTagsCache.clear();
        
        logger.info("Redis time index closed");
    }
}