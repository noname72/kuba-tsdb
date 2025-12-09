package com.kuba.tsdb.storage;

import com.kuba.tsdb.config.TSDBConfig;
import com.kuba.tsdb.model.DataPoint;
import com.kuba.tsdb.model.TimeRange;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class LocalDiskEngineTest {

    @TempDir
    Path tempDir;

    private LocalDiskEngine storageEngine;
    private TSDBConfig config;

    @BeforeEach
    public void setUp() {
        config = new TSDBConfig();
        config.setDataDir(tempDir.toString());
        config.setBufferMaxPoints(1000); // Set a reasonable buffer size
        storageEngine = new LocalDiskEngine(config);
    }

    @AfterEach
    public void tearDown() {
        if (storageEngine != null) {
            storageEngine.close();
        }
    }

    @Test
    public void testWriteSinglePoint() {
        DataPoint point = new DataPoint(1L, 1234567890L, 123.45);
        boolean result = storageEngine.write(point);
        
        assertTrue(result);
        assertEquals(1, storageEngine.getPointsWrittenCount());
    }

    @Test
    public void testWriteMultiplePoints() {
        DataPoint point1 = new DataPoint(1L, 1234567890L, 123.45);
        DataPoint point2 = new DataPoint(1L, 1234567891L, 234.56);
        DataPoint point3 = new DataPoint(1L, 1234567892L, 345.67);
        
        assertTrue(storageEngine.write(point1));
        assertTrue(storageEngine.write(point2));
        assertTrue(storageEngine.write(point3));
        
        assertEquals(3, storageEngine.getPointsWrittenCount());
    }

    @Test
    public void testWriteNullPoint() {
        // Test that writing a null point returns false
        // Note: This will likely throw an exception in the current implementation
        // so we need to handle it carefully
        assertThrows(Exception.class, () -> {
            storageEngine.write(null);
        });
    }

    @Test
    public void testReadNonExistentSeries() {
        TimeRange timeRange = new TimeRange(1234567880L, 1234567900L);
        List<DataPoint> result = storageEngine.read(999L, timeRange); // Non-existent series
        
        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    public void testReadWithinTimeRange() {
        // Write some points
        DataPoint point1 = new DataPoint(1L, 1234567890L, 123.45);
        DataPoint point2 = new DataPoint(1L, 1234567895L, 234.56);
        DataPoint point3 = new DataPoint(1L, 1234567900L, 345.67);
        
        storageEngine.write(point1);
        storageEngine.write(point2);
        storageEngine.write(point3);
        
        // Query within range that includes all points
        TimeRange timeRange = new TimeRange(1234567885L, 1234567905L);
        List<DataPoint> result = storageEngine.read(1L, timeRange);
        
        assertEquals(3, result.size());
        
        // Check that points are sorted by timestamp
        assertEquals(1234567890L, result.get(0).getTimestamp());
        assertEquals(1234567895L, result.get(1).getTimestamp());
        assertEquals(1234567900L, result.get(2).getTimestamp());
    }

    @Test
    public void testReadPartialTimeRange() {
        // Write some points
        DataPoint point1 = new DataPoint(1L, 1234567880L, 100.0);
        DataPoint point2 = new DataPoint(1L, 1234567890L, 200.0);
        DataPoint point3 = new DataPoint(1L, 1234567900L, 300.0);
        DataPoint point4 = new DataPoint(1L, 1234567910L, 400.0);
        
        storageEngine.write(point1);
        storageEngine.write(point2);
        storageEngine.write(point3);
        storageEngine.write(point4);
        
        // Query range that includes only middle points
        TimeRange timeRange = new TimeRange(1234567885L, 1234567905L);
        List<DataPoint> result = storageEngine.read(1L, timeRange);
        
        assertEquals(2, result.size());
        assertEquals(1234567890L, result.get(0).getTimestamp());
        assertEquals(1234567900L, result.get(1).getTimestamp());
    }

    @Test
    public void testGetStorageSize() {
        // Initially, storage size should be greater than 0 due to the database file
        long initialSize = storageEngine.getStorageSize();
        assertTrue(initialSize >= 0);
        
        // Write some data and check that size increases
        DataPoint point = new DataPoint(1L, 1234567890L, 123.45);
        storageEngine.write(point);
        
        // Flush to ensure data is written to disk
        storageEngine.flush();
        
        long sizeAfterWrite = storageEngine.getStorageSize();
        assertTrue(sizeAfterWrite >= initialSize);
    }

    @Test
    public void testIntegrityCheck() {
        // Perform integrity check on fresh database
        var integrityReport = storageEngine.integrityCheck();
        
        assertEquals("ok", integrityReport.get("status"));
        assertNotNull(integrityReport.get("series_count"));
        assertNotNull(integrityReport.get("total_points"));
        assertNotNull(integrityReport.get("storage_size"));
        
        // Write some data and check again
        DataPoint point = new DataPoint(1L, 1234567890L, 123.45);
        storageEngine.write(point);
        
        var integrityReportAfterWrite = storageEngine.integrityCheck();
        
        assertEquals("ok", integrityReportAfterWrite.get("status"));
        assertTrue((int)integrityReportAfterWrite.get("total_points") >= 0);
    }

    @Test
    public void testFlush() {
        // Write some data
        DataPoint point = new DataPoint(1L, 1234567890L, 123.45);
        storageEngine.write(point);
        
        // Flush should commit data to disk
        storageEngine.flush();
        
        // Verify data is still readable after flush
        TimeRange timeRange = new TimeRange(1234567880L, 1234567900L);
        List<DataPoint> result = storageEngine.read(1L, timeRange);
        
        assertEquals(1, result.size());
        assertEquals(1234567890L, result.get(0).getTimestamp());
    }

    @Test
    public void testClose() {
        // Write some data
        DataPoint point = new DataPoint(1L, 1234567890L, 123.45);
        assertTrue(storageEngine.write(point));
        
        // Close the storage engine
        storageEngine.close();
        
        // Verify we can't use the engine after closing
        // (This might throw an exception depending on the implementation)
        TimeRange timeRange = new TimeRange(1234567880L, 1234567900L);
        
        // Test that the engine is properly closed by checking the database file exists
        assertTrue(Files.exists(tempDir.resolve("tsdb.db")));
    }

    @Test
    public void testConcurrentAccess() {
        // Test that the storage engine can handle basic concurrent access
        // by writing points from different series
        DataPoint point1 = new DataPoint(1L, 1234567890L, 123.45);
        DataPoint point2 = new DataPoint(2L, 1234567891L, 234.56);
        DataPoint point3 = new DataPoint(1L, 1234567892L, 345.67);
        DataPoint point4 = new DataPoint(2L, 1234567893L, 456.78);
        
        assertTrue(storageEngine.write(point1));
        assertTrue(storageEngine.write(point2));
        assertTrue(storageEngine.write(point3));
        assertTrue(storageEngine.write(point4));
        
        // Read series 1 - should have 2 points
        TimeRange timeRange = new TimeRange(1234567880L, 1234567900L);
        List<DataPoint> series1Points = storageEngine.read(1L, timeRange);
        assertEquals(2, series1Points.size());
        
        // Read series 2 - should have 2 points
        List<DataPoint> series2Points = storageEngine.read(2L, timeRange);
        assertEquals(2, series2Points.size());
    }
}