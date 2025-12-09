package com.kuba.tsdb.api;

import com.kuba.tsdb.model.Series;
import com.kuba.tsdb.service.TimeSeriesDBService;
import com.kuba.tsdb.service.TimeSeriesDBServiceImpl;
import com.kuba.tsdb.config.TSDBConfig;

import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * REST endpoint for series management
 */
@Path("/series")
@Produces(MediaType.APPLICATION_JSON)
public class SeriesResource {
    private static final Logger logger = LoggerFactory.getLogger(SeriesResource.class);
    
    private final TimeSeriesDBService dbService;
    
    public SeriesResource() {
        TSDBConfig config = new TSDBConfig();
        this.dbService = new TimeSeriesDBServiceImpl(config);
    }
    
    /**
     * Register a new series
     */
    @POST
    public Response registerSeries(Map<String, Object> request) {
        try {
            String metric = (String) request.get("metric");
            @SuppressWarnings("unchecked")
            Map<String, String> tags = (Map<String, String>) request.get("tags");
            
            if (metric == null || metric.trim().isEmpty()) {
                return Response.status(Response.Status.BAD_REQUEST)
                        .entity("Missing metric parameter")
                        .build();
            }
            
            long seriesId = dbService.registerSeries(metric, tags);
            
            Map<String, Object> response = Map.of(
                "series_id", seriesId,
                "metric", metric,
                "tags", tags,
                "success", true
            );
            
            logger.info("Registered new series: id={}, metric={}, tags={}", seriesId, metric, tags);
            
            return Response.ok(response).build();
        } catch (Exception e) {
            logger.error("Error registering series: {}", e.getMessage(), e);
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity("Series registration failed: " + e.getMessage())
                    .build();
        }
    }
    
    /**
     * Find series by metric and tags
     */
    @GET
    @Path("/find")
    public Response findSeries(
            @QueryParam("metric") String metric,
            @QueryParam("tags") String tagsJson) {
        
        try {
            if (metric == null || metric.trim().isEmpty()) {
                return Response.status(Response.Status.BAD_REQUEST)
                        .entity("Missing metric parameter")
                        .build();
            }
            
            // Parse tags if provided
            Map<String, String> tags = parseTags(tagsJson);
            
            List<Series> seriesList;
            if (tags != null && !tags.isEmpty()) {
                seriesList = dbService.findSeriesByMetricAndTags(metric, tags);
            } else {
                seriesList = dbService.findSeriesByMetric(metric);
            }
            
            logger.info("Found {} series for metric '{}' with tags {}", 
                       seriesList.size(), metric, tags);
            
            return Response.ok(seriesList).build();
        } catch (Exception e) {
            logger.error("Error finding series: {}", e.getMessage(), e);
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity("Series lookup failed: " + e.getMessage())
                    .build();
        }
    }
    
    // Helper method to parse tags from JSON string
    private Map<String, String> parseTags(String tagsJson) {
        if (tagsJson == null || tagsJson.trim().isEmpty()) {
            return null;
        }
        
        // In a real system, we'd use a proper JSON parser like Jackson
        // For this implementation, we use basic string parsing for compatibility
        Map<String, String> tags = new java.util.HashMap<>();
        
        if (tagsJson.startsWith("{") && tagsJson.endsWith("}")) {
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
        
        return tags.isEmpty() ? null : tags;
    }
}