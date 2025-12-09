package com.kuba.tsdb.api;

import com.kuba.tsdb.model.DataPoint;
import com.kuba.tsdb.model.Series;
import com.kuba.tsdb.model.WriteResponse;
import com.kuba.tsdb.service.TimeSeriesDBService;
import com.kuba.tsdb.service.TimeSeriesDBServiceImpl;
import com.kuba.tsdb.config.TSDBConfig;

import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.UriInfo;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * REST endpoint for writing time series data
 */
@Path("/write")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class WriteResource {
    private static final Logger logger = LoggerFactory.getLogger(WriteResource.class);
    
    private final TimeSeriesDBService dbService;
    
    public WriteResource() {
        TSDBConfig config = new TSDBConfig();
        this.dbService = new TimeSeriesDBServiceImpl(config);
    }
    
    /**
     * Write a single series with data points
     */
    @POST
    public Response writeSeries(Series series) {
        try {
            if (series == null || series.getPoints() == null || series.getPoints().length == 0) {
                return Response.status(Response.Status.BAD_REQUEST)
                        .entity(new WriteResponse(false, 0, 0))
                        .build();
            }
            
            // Register or get existing series ID
            long seriesId = dbService.registerSeries(series.getMetric(), series.getTags());
            
            // Write all points in the series
            int pointsWritten = dbService.writePoints(List.of(series.getPoints()));
            
            WriteResponse response = new WriteResponse(true, seriesId, pointsWritten);
            logger.info("Wrote {} points to series {} (metric: {})", pointsWritten, seriesId, series.getMetric());
            
            return Response.ok(response).build();
        } catch (Exception e) {
            logger.error("Error writing series: {}", e.getMessage(), e);
            WriteResponse errorResponse = new WriteResponse(false, 0, 0);
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity(errorResponse)
                    .build();
        }
    }
    
    /**
     * Write a single data point
     */
    @POST
    @Path("/point")
    public Response writePoint(DataPoint point) {
        try {
            if (point == null) {
                return Response.status(Response.Status.BAD_REQUEST)
                        .entity(new WriteResponse(false, 0, 0))
                        .build();
            }
            
            boolean success = dbService.writePoint(point);
            WriteResponse response = new WriteResponse(success, point.getSeriesId(), success ? 1 : 0);
            
            if (success) {
                logger.info("Wrote point to series {} at timestamp {}", point.getSeriesId(), point.getTimestamp());
            } else {
                logger.error("Failed to write point to series {}", point.getSeriesId());
            }
            
            return Response.ok(response).build();
        } catch (Exception e) {
            logger.error("Error writing point: {}", e.getMessage(), e);
            WriteResponse errorResponse = new WriteResponse(false, 0, 0);
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity(errorResponse)
                    .build();
        }
    }
}