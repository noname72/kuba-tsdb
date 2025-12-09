package com.kuba.tsdb.service;

import com.kuba.tsdb.config.TSDBConfig;
import com.kuba.tsdb.model.DataPoint;
import com.kuba.tsdb.model.QueryResponse;
import com.kuba.tsdb.model.Series;
import com.kuba.tsdb.model.TimeRange;
import com.kuba.tsdb.storage.LocalDiskEngine;
import com.kuba.tsdb.storage.StorageEngine;
import com.kuba.tsdb.storage.TimeIndex;
import com.kuba.tsdb.storage.RedisTimeIndex;
import com.kuba.tsdb.storage.InMemoryTimeIndex;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Main implementation of the Time Series Database service
 */
public class TimeSeriesDBServiceImpl implements TimeSeriesDBService {
    private static final Logger logger = LoggerFactory.getLogger(TimeSeriesDBServiceImpl.class);
    
    private final TSDBConfig config;
    private final StorageEngine storage;
    private final TimeIndex timeIndex;
    private final AtomicLong seriesIdCounter = new AtomicLong(1);
    private final Map<String, Long> metricToSeriesId = new ConcurrentHashMap<>();
    
    public TimeSeriesDBServiceImpl(TSDBConfig config) {
        this.config = config;
        
        // Initialize storage engine
        this.storage = new LocalDiskEngine(config);
        
        // Initialize time index based on configuration
        if (config.isRedisEnabled()) {
            this.timeIndex = new RedisTimeIndex(config);
            logger.info("Using Redis-based time index");
        } else {
            this.timeIndex = new InMemoryTimeIndex();
            logger.info("Using in-memory time index");
        }
        
        logger.info("TimeSeriesDB service initialized with data directory: {}", config.getDataDir());
    }
    
    @Override
    public boolean writePoint(DataPoint point) {
        try {
            // Write to storage
            boolean result = storage.write(point);
            
            if (result) {
                // Update time index
                timeIndex.indexPoint(point.getSeriesId(), point.getTimestamp(), point.getSeriesId());
            }
            
            return result;
        } catch (Exception e) {
            logger.error("Error writing point: {}", e.getMessage(), e);
            return false;
        }
    }
    
    @Override
    public int writePoints(List<DataPoint> points) {
        if (points == null || points.isEmpty()) {
            return 0;
        }
        
        int written = 0;
        for (DataPoint point : points) {
            if (writePoint(point)) {
                written++;
            }
        }
        
        return written;
    }
    
    @Override
    public List<DataPoint> query(long seriesId, TimeRange timeRange) {
        return storage.read(seriesId, timeRange);
    }
    
    @Override
    public QueryResponse queryByMetric(String metric, TimeRange timeRange) {
        // Find all series IDs for this metric
        List<Long> seriesIds = timeIndex.findSeriesByMetric(metric);
        
        // Query each series and collect results
        List<Series> allSeries = seriesIds.stream()
            .map(seriesId -> {
                List<DataPoint> points = query(seriesId, timeRange);
                // Get series metadata to create a complete Series object
                // For now, we'll create a basic series object
                return new Series(seriesId, metric, null, points.toArray(new DataPoint[0]));
            })
            .filter(series -> series.getPoints() != null && series.getPoints().length > 0)
            .collect(Collectors.toList());
        
        return new QueryResponse("ok", allSeries, timeRange.getStart(), timeRange.getEnd(), "select", "sql");
    }
    
    @Override
    public QueryResponse queryByMetricAndTags(String metric, Map<String, String> tags, TimeRange timeRange) {
        // Find series that match both metric and tags
        List<Series> matchingSeries = findSeriesByMetricAndTags(metric, tags);
        
        // Query each matching series within the time range
        for (Series series : matchingSeries) {
            List<DataPoint> points = query(series.getSeriesId(), timeRange);
            series.setPoints(points.toArray(new DataPoint[0]));
        }
        
        return new QueryResponse("ok", matchingSeries, timeRange.getStart(), timeRange.getEnd(), "select", "sql");
    }
    
    @Override
    public long registerSeries(String metric, Map<String, String> tags) {
        String key = metric + tags.toString(); // Create a unique key for metric+tags
        Long existingId = metricToSeriesId.get(key);
        
        if (existingId != null) {
            return existingId;
        }
        
        long newSeriesId = seriesIdCounter.getAndIncrement();
        metricToSeriesId.put(key, newSeriesId);
        
        // Register with time index
        timeIndex.registerSeries(newSeriesId, metric, tags);
        
        logger.debug("Registered new series: id={}, metric={}, tags={}", newSeriesId, metric, tags);
        return newSeriesId;
    }
    
    @Override
    public List<Series> findSeriesByMetric(String metric) {
        List<Long> seriesIds = timeIndex.findSeriesByMetric(metric);
        return seriesIds.stream()
            .map(seriesId -> {
                // Get series metadata from time index
                Map<String, String> tags = timeIndex.getSeriesTags(seriesId);
                return new Series(seriesId, metric, tags, new DataPoint[0]); // No points yet
            })
            .collect(Collectors.toList());
    }
    
    @Override
    public List<Series> findSeriesByMetricAndTags(String metric, Map<String, String> tags) {
        return timeIndex.findSeriesByMetricAndTags(metric, tags).stream()
            .map(seriesId -> new Series(seriesId, metric, tags, new DataPoint[0]))
            .collect(Collectors.toList());
    }
    
    @Override
    public Map<String, Object> getStats() {
        Map<String, Object> stats = new ConcurrentHashMap<>();
        
        stats.put("data_dir", config.getDataDir());
        stats.put("series_count", timeIndex.getSeriesCount());
        stats.put("storage_size", storage.getStorageSize());
        stats.put("redis_enabled", config.isRedisEnabled());
        stats.put("points_written", storage.getPointsWrittenCount());
        
        return stats;
    }
    
    @Override
    public Map<String, Object> runIntegrityCheck() {
        return storage.integrityCheck();
    }
    
    @Override
    public void flushAll() {
        storage.flush();
    }
    
    @Override
    public void close() {
        flushAll();
        if (timeIndex != null) {
            timeIndex.close();
        }
        if (storage != null) {
            storage.close();
        }
        logger.info("TimeSeriesDB service closed");
    }
}