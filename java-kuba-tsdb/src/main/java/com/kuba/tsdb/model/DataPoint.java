package com.kuba.tsdb.model;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Represents a single time-series data point with timestamp and value
 */
public class DataPoint {
    @JsonProperty("series_id")
    private long seriesId;
    
    @JsonProperty("timestamp")
    private long timestamp;
    
    @JsonProperty("value")
    private double value;
    
    public DataPoint() {
        // Default constructor for JSON deserialization
    }
    
    public DataPoint(long seriesId, long timestamp, double value) {
        this.seriesId = seriesId;
        this.timestamp = timestamp;
        this.value = value;
    }
    
    public long getSeriesId() {
        return seriesId;
    }
    
    public void setSeriesId(long seriesId) {
        this.seriesId = seriesId;
    }
    
    public long getTimestamp() {
        return timestamp;
    }
    
    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }
    
    public double getValue() {
        return value;
    }
    
    public void setValue(double value) {
        this.value = value;
    }
    
    @Override
    public String toString() {
        return "DataPoint{" +
                "seriesId=" + seriesId +
                ", timestamp=" + timestamp +
                ", value=" + value +
                '}';
    }
}