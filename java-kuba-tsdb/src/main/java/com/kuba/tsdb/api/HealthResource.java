package com.kuba.tsdb.api;

import com.kuba.tsdb.service.TimeSeriesDBService;
import com.kuba.tsdb.service.TimeSeriesDBServiceImpl;
import com.kuba.tsdb.config.TSDBConfig;

import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * REST endpoint for health checks
 */
@Path("/health")
@Produces(MediaType.APPLICATION_JSON)
public class HealthResource {
    private static final Logger logger = LoggerFactory.getLogger(HealthResource.class);
    
    private final TimeSeriesDBService dbService;
    
    public HealthResource() {
        TSDBConfig config = new TSDBConfig();
        this.dbService = new TimeSeriesDBServiceImpl(config);
    }
    
    /**
     * Health check endpoint
     */
    @GET
    public Response healthCheck() {
        try {
            // Perform basic health check by getting stats
            Map<String, Object> stats = dbService.getStats();
            
            Map<String, Object> health = Map.of(
                "status", "healthy",
                "timestamp", System.currentTimeMillis(),
                "data_dir", stats.get("data_dir"),
                "series_count", stats.get("series_count"),
                "storage_size", stats.get("storage_size")
            );
            
            logger.debug("Health check performed successfully");
            return Response.ok(health).build();
        } catch (Exception e) {
            logger.error("Health check failed: {}", e.getMessage(), e);
            
            Map<String, Object> health = Map.of(
                "status", "unhealthy",
                "error", e.getMessage(),
                "timestamp", System.currentTimeMillis()
            );
            
            return Response.status(Response.Status.SERVICE_UNAVAILABLE)
                    .entity(health)
                    .build();
        }
    }
    
    /**
     * Metrics endpoint (for Prometheus compatibility)
     */
    @GET
    @Path("/metrics")
    @Produces("text/plain")
    public Response metrics() {
        // In a real implementation, we would return Prometheus metrics
        // For now, return a simple text response
        String metrics = "# HELP tsdb_up Whether the TSDB service is up\n" +
                        "# TYPE tsdb_up gauge\n" +
                        "tsdb_up 1\n" +
                        "# HELP tsdb_series_count Number of time series\n" +
                        "# TYPE tsdb_series_count gauge\n" +
                        "tsdb_series_count " + dbService.getStats().get("series_count") + "\n";
        
        return Response.ok(metrics).build();
    }
}