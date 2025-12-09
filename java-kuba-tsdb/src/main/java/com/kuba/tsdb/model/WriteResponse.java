package com.kuba.tsdb.model;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Response for write operations
 */
public class WriteResponse {
    @JsonProperty("success")
    private boolean success;
    
    @JsonProperty("series_id")
    private long seriesId;
    
    @JsonProperty("points_written")
    private int pointsWritten;
    
    public WriteResponse() {
        // Default constructor for JSON deserialization
    }
    
    public WriteResponse(boolean success, long seriesId, int pointsWritten) {
        this.success = success;
        this.seriesId = seriesId;
        this.pointsWritten = pointsWritten;
    }
    
    public boolean isSuccess() {
        return success;
    }
    
    public void setSuccess(boolean success) {
        this.success = success;
    }
    
    public long getSeriesId() {
        return seriesId;
    }
    
    public void setSeriesId(long seriesId) {
        this.seriesId = seriesId;
    }
    
    public int getPointsWritten() {
        return pointsWritten;
    }
    
    public void setPointsWritten(int pointsWritten) {
        this.pointsWritten = pointsWritten;
    }
    
    @Override
    public String toString() {
        return "WriteResponse{" +
                "success=" + success +
                ", seriesId=" + seriesId +
                ", pointsWritten=" + pointsWritten +
                '}';
    }
}