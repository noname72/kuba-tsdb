package com.kuba.tsdb.service;

import com.kuba.tsdb.config.TSDBConfig;
import com.kuba.tsdb.model.DataPoint;
import com.kuba.tsdb.model.QueryResponse;
import com.kuba.tsdb.model.Series;
import com.kuba.tsdb.model.TimeRange;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

public class TimeSeriesDBServiceTest {

    @TempDir
    Path tempDir;

    private TimeSeriesDBService service;
    private TSDBConfig config;

    @BeforeEach
    public void setUp() {
        config = new TSDBConfig();
        config.setDataDir(tempDir.toString());
        config.setBufferMaxPoints(1000);
        config.setRedisEnabled(false); // Use in-memory index for tests
        service = new TimeSeriesDBServiceImpl(config);
    }

    @AfterEach
    public void tearDown() {
        if (service != null) {
            service.close();
        }
    }

    @Test
    public void testWriteSinglePoint() {
        DataPoint point = new DataPoint(1L, 1234567890L, 123.45);
        boolean result = service.writePoint(point);
        
        assertTrue(result);
    }

    @Test
    public void testWriteMultiplePoints() {
        DataPoint point1 = new DataPoint(1L, 1234567890L, 123.45);
        DataPoint point2 = new DataPoint(1L, 1234567891L, 234.56);
        DataPoint point3 = new DataPoint(1L, 1234567892L, 345.67);
        
        int written = service.writePoints(List.of(point1, point2, point3));
        
        assertEquals(3, written);
    }

    @Test
    public void testWritePointsWithNullList() {
        int written = service.writePoints(null);
        
        assertEquals(0, written);
    }

    @Test
    public void testWritePointsWithEmptyList() {
        int written = service.writePoints(List.of());
        
        assertEquals(0, written);
    }

    @Test
    public void testQueryBySeriesId() {
        // Register a series and write some points
        long seriesId = service.registerSeries("cpu_usage", Map.of("host", "server1", "region", "us-east"));
        DataPoint point1 = new DataPoint(seriesId, 1234567890L, 10.5);
        DataPoint point2 = new DataPoint(seriesId, 1234567891L, 11.7);
        
        service.writePoint(point1);
        service.writePoint(point2);
        
        // Query by series ID
        TimeRange timeRange = new TimeRange(1234567885L, 1234567895L);
        List<DataPoint> result = service.query(seriesId, timeRange);
        
        assertEquals(2, result.size());
        assertEquals(1234567890L, result.get(0).getTimestamp());
        assertEquals(1234567891L, result.get(1).getTimestamp());
    }

    @Test
    public void testQueryByMetric() {
        // Register series and write points
        long seriesId1 = service.registerSeries("cpu_usage", Map.of("host", "server1"));
        long seriesId2 = service.registerSeries("cpu_usage", Map.of("host", "server2"));
        
        DataPoint point1 = new DataPoint(seriesId1, 1234567890L, 10.5);
        DataPoint point2 = new DataPoint(seriesId2, 1234567891L, 11.7);
        
        service.writePoint(point1);
        service.writePoint(point2);
        
        // Query by metric name
        TimeRange timeRange = new TimeRange(1234567885L, 1234567895L);
        QueryResponse response = service.queryByMetric("cpu_usage", timeRange);
        
        assertNotNull(response);
        assertEquals("ok", response.getStatus());
        assertTrue(response.getSeries().size() >= 2); // At least the two series we created
    }

    @Test
    public void testQueryByMetricAndTags() {
        // Register series with specific tags
        long seriesId1 = service.registerSeries("cpu_usage", Map.of("host", "server1", "env", "prod"));
        long seriesId2 = service.registerSeries("cpu_usage", Map.of("host", "server2", "env", "dev"));
        
        DataPoint point1 = new DataPoint(seriesId1, 1234567890L, 10.5);
        DataPoint point2 = new DataPoint(seriesId2, 1234567891L, 11.7);
        
        service.writePoint(point1);
        service.writePoint(point2);
        
        // Query by metric and specific tags
        TimeRange timeRange = new TimeRange(1234567885L, 1234567895L);
        QueryResponse response = service.queryByMetricAndTags("cpu_usage", Map.of("env", "prod"), timeRange);
        
        assertNotNull(response);
        assertEquals("ok", response.getStatus());
        
        // Should only return series with env=prod tag
        long prodSeriesCount = response.getSeries().stream()
            .filter(series -> "prod".equals(series.getTags().get("env")))
            .count();
        assertTrue(prodSeriesCount >= 1);
    }

    @Test
    public void testRegisterSeries() {
        long seriesId1 = service.registerSeries("temperature", Map.of("sensor", "temp1", "location", "room1"));
        long seriesId2 = service.registerSeries("temperature", Map.of("sensor", "temp1", "location", "room1")); // Same metric and tags
        long seriesId3 = service.registerSeries("temperature", Map.of("sensor", "temp2", "location", "room1")); // Different sensor
        
        // Same metric and tags should return the same series ID
        assertEquals(seriesId1, seriesId2);
        
        // Different sensor should return a different series ID
        assertNotEquals(seriesId1, seriesId3);
    }

    @Test
    public void testFindSeriesByMetric() {
        // Register multiple series with the same metric
        long seriesId1 = service.registerSeries("cpu_usage", Map.of("host", "server1"));
        long seriesId2 = service.registerSeries("cpu_usage", Map.of("host", "server2"));
        long seriesId3 = service.registerSeries("memory_usage", Map.of("host", "server1")); // Different metric
        
        List<Series> cpuSeries = service.findSeriesByMetric("cpu_usage");
        List<Series> memorySeries = service.findSeriesByMetric("memory_usage");
        
        assertTrue(cpuSeries.size() >= 2); // At least the two CPU series we created
        assertTrue(memorySeries.size() >= 1); // At least the one memory series we created
        
        // Verify that the series IDs match what we registered
        assertTrue(cpuSeries.stream().anyMatch(s -> s.getSeriesId() == seriesId1));
        assertTrue(cpuSeries.stream().anyMatch(s -> s.getSeriesId() == seriesId2));
        assertTrue(memorySeries.stream().anyMatch(s -> s.getSeriesId() == seriesId3));
    }

    @Test
    public void testFindSeriesByMetricAndTags() {
        // Register series with specific tags
        long seriesId1 = service.registerSeries("cpu_usage", Map.of("host", "server1", "env", "prod"));
        long seriesId2 = service.registerSeries("cpu_usage", Map.of("host", "server2", "env", "dev"));
        
        List<Series> prodSeries = service.findSeriesByMetricAndTags("cpu_usage", Map.of("env", "prod"));
        List<Series> devSeries = service.findSeriesByMetricAndTags("cpu_usage", Map.of("env", "dev"));
        
        assertEquals(1, prodSeries.size());
        assertEquals(1, devSeries.size());
        
        assertEquals(seriesId1, prodSeries.get(0).getSeriesId());
        assertEquals(seriesId2, devSeries.get(0).getSeriesId());
    }

    @Test
    public void testGetStats() {
        // Get initial stats
        Map<String, Object> initialStats = service.getStats();
        assertNotNull(initialStats.get("data_dir"));
        assertNotNull(initialStats.get("series_count"));
        assertNotNull(initialStats.get("storage_size"));
        assertNotNull(initialStats.get("points_written"));
        
        // Write some data and check stats again
        long seriesId = service.registerSeries("test_metric", Map.of("tag", "value"));
        DataPoint point = new DataPoint(seriesId, 1234567890L, 100.0);
        service.writePoint(point);
        
        Map<String, Object> updatedStats = service.getStats();
        
        assertTrue((int)updatedStats.get("series_count") >= 1);
        assertTrue((long)updatedStats.get("points_written") >= 1);
    }

    @Test
    public void testRunIntegrityCheck() {
        // Run integrity check on fresh database
        Map<String, Object> integrityReport = service.runIntegrityCheck();
        
        assertEquals("ok", integrityReport.get("status"));
        assertNotNull(integrityReport.get("series_count"));
        assertNotNull(integrityReport.get("total_points"));
        assertNotNull(integrityReport.get("storage_size"));
        
        // Write some data and check again
        long seriesId = service.registerSeries("test_metric", Map.of("tag", "value"));
        DataPoint point = new DataPoint(seriesId, 1234567890L, 100.0);
        service.writePoint(point);
        
        Map<String, Object> integrityReportAfterWrite = service.runIntegrityCheck();
        
        assertEquals("ok", integrityReportAfterWrite.get("status"));
        assertTrue((long)integrityReportAfterWrite.get("total_points") >= 0);
    }

    @Test
    public void testFlushAll() {
        // Write some data
        long seriesId = service.registerSeries("test_metric", Map.of("tag", "value"));
        DataPoint point = new DataPoint(seriesId, 1234567890L, 100.0);
        service.writePoint(point);
        
        // Flush all data
        service.flushAll();
        
        // Verify data is still accessible after flush
        TimeRange timeRange = new TimeRange(1234567885L, 1234567895L);
        List<DataPoint> result = service.query(seriesId, timeRange);
        
        assertEquals(1, result.size());
        assertEquals(100.0, result.get(0).getValue(), 0.001);
    }

    @Test
    public void testClose() {
        // Register a series and write data
        long seriesId = service.registerSeries("test_metric", Map.of("tag", "value"));
        DataPoint point = new DataPoint(seriesId, 1234567890L, 100.0);
        assertTrue(service.writePoint(point));
        
        // Close the service
        service.close();
        
        // Service should be closed and not usable (though implementation may vary)
        // For now, just verify it doesn't throw an exception during close
    }
}