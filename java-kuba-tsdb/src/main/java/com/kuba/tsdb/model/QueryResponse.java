package com.kuba.tsdb.model;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/**
 * Response for query operations
 */
public class QueryResponse {
    @JsonProperty("status")
    private String status;
    
    @JsonProperty("series")
    private List<Series> series;
    
    @JsonProperty("from_date")
    private long fromDate;
    
    @JsonProperty("to_date")
    private long toDate;
    
    @JsonProperty("query_type")
    private String queryType;
    
    @JsonProperty("language")
    private String language;
    
    public QueryResponse() {
        // Default constructor for JSON deserialization
    }
    
    public QueryResponse(String status, List<Series> series, long fromDate, long toDate, String queryType, String language) {
        this.status = status;
        this.series = series;
        this.fromDate = fromDate;
        this.toDate = toDate;
        this.queryType = queryType;
        this.language = language;
    }
    
    public String getStatus() {
        return status;
    }
    
    public void setStatus(String status) {
        this.status = status;
    }
    
    public List<Series> getSeries() {
        return series;
    }
    
    public void setSeries(List<Series> series) {
        this.series = series;
    }
    
    public long getFromDate() {
        return fromDate;
    }
    
    public void setFromDate(long fromDate) {
        this.fromDate = fromDate;
    }
    
    public long getToDate() {
        return toDate;
    }
    
    public void setToDate(long toDate) {
        this.toDate = toDate;
    }
    
    public String getQueryType() {
        return queryType;
    }
    
    public void setQueryType(String queryType) {
        this.queryType = queryType;
    }
    
    public String getLanguage() {
        return language;
    }
    
    public void setLanguage(String language) {
        this.language = language;
    }
    
    @Override
    public String toString() {
        return "QueryResponse{" +
                "status='" + status + '\'' +
                ", seriesCount=" + (series != null ? series.size() : 0) +
                ", fromDate=" + fromDate +
                ", toDate=" + toDate +
                ", queryType='" + queryType + '\'' +
                ", language='" + language + '\'' +
                '}';
    }
}