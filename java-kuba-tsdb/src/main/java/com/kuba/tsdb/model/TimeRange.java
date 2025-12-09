package com.kuba.tsdb.model;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Represents a time range with start and end timestamps
 */
public class TimeRange {
    @JsonProperty("start")
    private long start;
    
    @JsonProperty("end")
    private long end;
    
    public TimeRange() {
        // Default constructor for JSON deserialization
    }
    
    public TimeRange(long start, long end) {
        this.start = start;
        this.end = end;
    }
    
    public long getStart() {
        return start;
    }
    
    public void setStart(long start) {
        this.start = start;
    }
    
    public long getEnd() {
        return end;
    }
    
    public void setEnd(long end) {
        this.end = end;
    }
    
    public boolean contains(long timestamp) {
        return timestamp >= start && timestamp <= end;
    }
    
    public long getDuration() {
        return end - start;
    }
    
    @Override
    public String toString() {
        return "TimeRange{" +
                "start=" + start +
                ", end=" + end +
                '}';
    }
}