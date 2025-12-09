package com.kuba.tsdb.service;

import com.kuba.tsdb.model.DataPoint;
import com.kuba.tsdb.model.QueryResponse;
import com.kuba.tsdb.model.Series;
import com.kuba.tsdb.model.TimeRange;

import java.util.List;
import java.util.Map;

/**
 * Main interface for the Time Series Database service
 */
public interface TimeSeriesDBService {
    
    /**
     * Write a single data point to the database
     */
    boolean writePoint(DataPoint point);
    
    /**
     * Write multiple data points in a batch
     */
    int writePoints(List<DataPoint> points);
    
    /**
     * Query data points by series ID and time range
     */
    List<DataPoint> query(long seriesId, TimeRange timeRange);
    
    /**
     * Query data points by metric name and time range
     */
    QueryResponse queryByMetric(String metric, TimeRange timeRange);
    
    /**
     * Query data points by metric name, tags, and time range
     */
    QueryResponse queryByMetricAndTags(String metric, Map<String, String> tags, TimeRange timeRange);
    
    /**
     * Register a new series with metric name and tags
     */
    long registerSeries(String metric, Map<String, String> tags);
    
    /**
     * Find series by metric name
     */
    List<Series> findSeriesByMetric(String metric);
    
    /**
     * Find series by metric name and tags
     */
    List<Series> findSeriesByMetricAndTags(String metric, Map<String, String> tags);
    
    /**
     * Get database statistics
     */
    Map<String, Object> getStats();
    
    /**
     * Run integrity check on storage
     */
    Map<String, Object> runIntegrityCheck();
    
    /**
     * Flush all active buffers to disk
     */
    void flushAll();
    
    /**
     * Close the database and release resources
     */
    void close();
}