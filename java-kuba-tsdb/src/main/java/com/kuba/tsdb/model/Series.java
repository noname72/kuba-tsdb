package com.kuba.tsdb.model;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.Map;

/**
 * Represents a time series with metadata and data points
 */
public class Series {
    @JsonProperty("series_id")
    private long seriesId;
    
    @JsonProperty("metric")
    private String metric;
    
    @JsonProperty("tags")
    private Map<String, String> tags;
    
    @JsonProperty("points")
    private DataPoint[] points;
    
    public Series() {
        // Default constructor for JSON deserialization
    }
    
    public Series(long seriesId, String metric, Map<String, String> tags, DataPoint[] points) {
        this.seriesId = seriesId;
        this.metric = metric;
        this.tags = tags;
        this.points = points;
    }
    
    public long getSeriesId() {
        return seriesId;
    }
    
    public void setSeriesId(long seriesId) {
        this.seriesId = seriesId;
    }
    
    public String getMetric() {
        return metric;
    }
    
    public void setMetric(String metric) {
        this.metric = metric;
    }
    
    public Map<String, String> getTags() {
        return tags;
    }
    
    public void setTags(Map<String, String> tags) {
        this.tags = tags;
    }
    
    public DataPoint[] getPoints() {
        return points;
    }
    
    public void setPoints(DataPoint[] points) {
        this.points = points;
    }
    
    @Override
    public String toString() {
        return "Series{" +
                "seriesId=" + seriesId +
                ", metric='" + metric + '\'' +
                ", tags=" + tags +
                ", pointsCount=" + (points != null ? points.length : 0) +
                '}';
    }
}