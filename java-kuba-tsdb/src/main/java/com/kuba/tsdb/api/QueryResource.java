package com.kuba.tsdb.api;

import com.kuba.tsdb.model.QueryResponse;
import com.kuba.tsdb.model.Series;
import com.kuba.tsdb.model.TimeRange;
import com.kuba.tsdb.model.DataPoint;
import com.kuba.tsdb.service.TimeSeriesDBService;
import com.kuba.tsdb.service.TimeSeriesDBServiceImpl;
import com.kuba.tsdb.config.TSDBConfig;

import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.ArrayList;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * REST endpoint for querying time series data
 */
@Path("/query")
@Produces(MediaType.APPLICATION_JSON)
public class QueryResource {
    private static final Logger logger = LoggerFactory.getLogger(QueryResource.class);
    
    private final TimeSeriesDBService dbService;
    
    public QueryResource() {
        TSDBConfig config = new TSDBConfig();
        this.dbService = new TimeSeriesDBServiceImpl(config);
    }
    
    /**
     * Query data points by metric name and time range
     */
    @GET
    public Response queryByMetric(
            @QueryParam("metric") String metric,
            @QueryParam("start") Long start,
            @QueryParam("end") Long end,
            @QueryParam("tags") String tagsJson) {
        
        try {
            if (metric == null || start == null || end == null) {
                return Response.status(Response.Status.BAD_REQUEST)
                        .entity("Missing required parameters: metric, start, end")
                        .build();
            }
            
            TimeRange timeRange = new TimeRange(start, end);
            
            // Parse tags if provided
            Map<String, String> tags = null;
            if (tagsJson != null && !tagsJson.isEmpty()) {
                tags = parseTags(tagsJson);
            }
            
            QueryResponse response;
            if (tags != null && !tags.isEmpty()) {
                response = dbService.queryByMetricAndTags(metric, tags, timeRange);
            } else {
                response = dbService.queryByMetric(metric, timeRange);
            }
            
            logger.info("Query executed: metric={}, timeRange=[{}, {}], seriesCount={}", 
                       metric, start, end, response.getSeries() != null ? response.getSeries().size() : 0);
            
            return Response.ok(response).build();
        } catch (Exception e) {
            logger.error("Error executing query: {}", e.getMessage(), e);
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity("Query execution failed: " + e.getMessage())
                    .build();
        }
    }
    
    /**
     * Execute SQL or PromQL queries
     */
    @POST
    @Path("/sql")
    @Consumes(MediaType.APPLICATION_JSON)
    public Response executeSqlPromqlQuery(Map<String, Object> queryRequest) {
        try {
            String query = (String) queryRequest.get("query");
            String language = (String) queryRequest.get("language");
            
            if (query == null || query.trim().isEmpty()) {
                return Response.status(Response.Status.BAD_REQUEST)
                        .entity("Missing query parameter")
                        .build();
            }
            
            if (language == null) {
                language = "sql"; // Default to SQL
            }
            
            // In a real implementation, we would parse and execute the query
            // For now, we'll return a basic response structure with some mock data
            // This would connect to an actual query engine in production
            List<Series> mockSeries = new ArrayList<>();
            if (query.toLowerCase().contains("select") || query.toLowerCase().contains("from")) {
                // Mock a SQL-like query response
                mockSeries.add(new Series(1L, "mock_metric", Map.of("env", "test"), new DataPoint[0]));
            }
            long currentTime = System.currentTimeMillis();
            QueryResponse response = new QueryResponse("ok", mockSeries, currentTime - 3600000, currentTime, query, language);
            
            logger.info("Executed {} query: {}", language, query);
            
            return Response.ok(response).build();
        } catch (Exception e) {
            logger.error("Error executing SQL/PromQL query: {}", e.getMessage(), e);
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity("Query execution failed: " + e.getMessage())
                    .build();
        }
    }
    
    // Helper method to parse tags from JSON string
    private Map<String, String> parseTags(String tagsJson) {
        // In a real system, we'd use a proper JSON parser like Jackson
        // For this implementation, we use basic string parsing for compatibility
        Map<String, String> tags = new HashMap<>();
        
        if (tagsJson != null && tagsJson.startsWith("{") && tagsJson.endsWith("}")) {
            // Remove outer braces
            String content = tagsJson.substring(1, tagsJson.length() - 1);
            
            // Simple parsing of "key":"value" pairs
            String[] pairs = content.split(",");
            for (String pair : pairs) {
                String[] keyValue = pair.split(":");
                if (keyValue.length == 2) {
                    String key = keyValue[0].trim().replaceAll("\"", "");
                    String value = keyValue[1].trim().replaceAll("\"", "");
                    tags.put(key, value);
                }
            }
        }
        
        return tags;
    }
}