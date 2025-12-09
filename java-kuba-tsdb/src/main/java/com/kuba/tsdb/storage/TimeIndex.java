package com.kuba.tsdb.storage;

import java.util.List;
import java.util.Map;

/**
 * Interface for time-based indexing to efficiently find series by time range
 */
public interface TimeIndex {
    
    /**
     * Index a data point with its timestamp and series ID
     */
    void indexPoint(long seriesId, long timestamp, long indexedValue);
    
    /**
     * Register a new series with metric name and tags
     */
    void registerSeries(long seriesId, String metric, Map<String, String> tags);
    
    /**
     * Find series IDs by metric name
     */
    List<Long> findSeriesByMetric(String metric);
    
    /**
     * Find series IDs by metric name and tags
     */
    List<Long> findSeriesByMetricAndTags(String metric, Map<String, String> tags);
    
    /**
     * Get tags for a specific series
     */
    Map<String, String> getSeriesTags(long seriesId);
    
    /**
     * Get the total count of series
     */
    int getSeriesCount();
    
    /**
     * Close the time index and release resources
     */
    void close();
}