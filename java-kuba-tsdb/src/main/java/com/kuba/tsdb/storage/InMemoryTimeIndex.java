package com.kuba.tsdb.storage;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * In-memory time index implementation for single-node deployments
 */
public class InMemoryTimeIndex implements TimeIndex {
    private static final Logger logger = LoggerFactory.getLogger(InMemoryTimeIndex.class);
    
    // Maps series ID to its metric name
    private final Map<Long, String> seriesToMetric = new ConcurrentHashMap<>();
    
    // Maps series ID to its tags
    private final Map<Long, Map<String, String>> seriesToTags = new ConcurrentHashMap<>();
    
    // Maps metric name to set of series IDs
    private final Map<String, Set<Long>> metricToSeries = new ConcurrentHashMap<>();
    
    // Maps metric name + tag combination to set of series IDs
    private final Map<String, Set<Long>> metricTagsToSeries = new ConcurrentHashMap<>();
    
    // Time-based index: maps timestamp ranges to series IDs for efficient time range queries
    private final Map<Long, Set<Long>> timeToSeries = new ConcurrentHashMap<>();
    
    public InMemoryTimeIndex() {
        logger.info("In-memory time index initialized");
    }
    
    @Override
    public void indexPoint(long seriesId, long timestamp, long indexedValue) {
        // Add to time-based index
        long timeBucket = timestamp / 3600000L; // Group by hour (3600000 ms)
        timeToSeries.computeIfAbsent(timeBucket, k -> ConcurrentHashMap.newKeySet()).add(seriesId);
    }
    
    @Override
    public void registerSeries(long seriesId, String metric, Map<String, String> tags) {
        // Store metric and tags for this series
        seriesToMetric.put(seriesId, metric);
        seriesToTags.put(seriesId, new HashMap<>(tags));
        
        // Add to metric-to-series index
        metricToSeries.computeIfAbsent(metric, k -> ConcurrentHashMap.newKeySet()).add(seriesId);
        
        // Add to metric+tags-to-series index
        String metricTagsKey = createMetricTagsKey(metric, tags);
        metricTagsToSeries.computeIfAbsent(metricTagsKey, k -> ConcurrentHashMap.newKeySet()).add(seriesId);
        
        logger.debug("Registered series {} for metric '{}' with tags {}", seriesId, metric, tags);
    }
    
    @Override
    public List<Long> findSeriesByMetric(String metric) {
        Set<Long> seriesIds = metricToSeries.get(metric);
        return seriesIds != null ? new ArrayList<>(seriesIds) : new ArrayList<>();
    }
    
    @Override
    public List<Long> findSeriesByMetricAndTags(String metric, Map<String, String> tags) {
        String metricTagsKey = createMetricTagsKey(metric, tags);
        Set<Long> seriesIds = metricTagsToSeries.get(metricTagsKey);
        return seriesIds != null ? new ArrayList<>(seriesIds) : new ArrayList<>();
    }
    
    @Override
    public Map<String, String> getSeriesTags(long seriesId) {
        Map<String, String> tags = seriesToTags.get(seriesId);
        return tags != null ? new HashMap<>(tags) : new HashMap<>();
    }
    
    @Override
    public int getSeriesCount() {
        return seriesToMetric.size();
    }
    
    @Override
    public void close() {
        // Clear all maps to free memory
        seriesToMetric.clear();
        seriesToTags.clear();
        metricToSeries.clear();
        metricTagsToSeries.clear();
        timeToSeries.clear();
        
        logger.info("In-memory time index closed");
    }
    
    private String createMetricTagsKey(String metric, Map<String, String> tags) {
        // Create a unique key from metric and tags
        StringBuilder keyBuilder = new StringBuilder(metric);
        if (tags != null) {
            // Sort tags by key to ensure consistent ordering
            List<String> sortedKeys = tags.keySet().stream()
                    .sorted()
                    .collect(Collectors.toList());
            
            for (String tagKey : sortedKeys) {
                keyBuilder.append("|").append(tagKey).append("=").append(tags.get(tagKey));
            }
        }
        return keyBuilder.toString();
    }
}