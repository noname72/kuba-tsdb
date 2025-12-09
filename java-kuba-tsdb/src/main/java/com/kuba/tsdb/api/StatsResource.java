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
 * REST endpoint for database statistics
 */
@Path("/stats")
@Produces(MediaType.APPLICATION_JSON)
public class StatsResource {
    private static final Logger logger = LoggerFactory.getLogger(StatsResource.class);
    
    private final TimeSeriesDBService dbService;
    
    public StatsResource() {
        TSDBConfig config = new TSDBConfig();
        this.dbService = new TimeSeriesDBServiceImpl(config);
    }
    
    /**
     * Get database statistics
     */
    @GET
    public Response getStats() {
        try {
            Map<String, Object> stats = dbService.getStats();
            logger.info("Retrieved database statistics");
            return Response.ok(stats).build();
        } catch (Exception e) {
            logger.error("Error getting database stats: {}", e.getMessage(), e);
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity("Stats retrieval failed: " + e.getMessage())
                    .build();
        }
    }
    
    /**
     * Run integrity check on storage
     */
    @POST
    @Path("/integrity/scan")
    @Consumes(MediaType.APPLICATION_JSON)
    public Response runIntegrityCheck(Map<String, Object> request) {
        try {
            Map<String, Object> report = dbService.runIntegrityCheck();
            logger.info("Completed integrity check");
            return Response.ok(report).build();
        } catch (Exception e) {
            logger.error("Error running integrity check: {}", e.getMessage(), e);
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity("Integrity check failed: " + e.getMessage())
                    .build();
        }
    }
}