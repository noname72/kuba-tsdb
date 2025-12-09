package com.kuba.tsdb.storage;

import com.kuba.tsdb.model.DataPoint;
import com.kuba.tsdb.model.TimeRange;

import java.util.List;
import java.util.Map;

/**
 * Interface for storage engine that handles data persistence
 */
public interface StorageEngine {
    
    /**
     * Write a single data point to storage
     */
    boolean write(DataPoint point);
    
    /**
     * Read data points for a series within a time range
     */
    List<DataPoint> read(long seriesId, TimeRange timeRange);
    
    /**
     * Get the size of storage in bytes
     */
    long getStorageSize();
    
    /**
     * Get the total number of points written
     */
    long getPointsWrittenCount();
    
    /**
     * Run integrity check on storage
     */
    Map<String, Object> integrityCheck();
    
    /**
     * Flush all pending writes to disk
     */
    void flush();
    
    /**
     * Close the storage engine and release resources
     */
    void close();
}