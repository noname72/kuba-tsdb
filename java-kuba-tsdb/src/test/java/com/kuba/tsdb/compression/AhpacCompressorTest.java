package com.kuba.tsdb.compression;

import com.kuba.tsdb.model.DataPoint;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;

public class AhpacCompressorTest {

    private AhpacCompressor compressor;

    @BeforeEach
    public void setUp() {
        compressor = new AhpacCompressor();
    }

    @Test
    public void testCompressSinglePoint() {
        List<DataPoint> points = List.of(new DataPoint(1L, 1234567890L, 123.45));
        byte[] compressed = compressor.compress(points);
        
        // Each point should take 24 bytes (8+8+8)
        assertEquals(24, compressed.length);
    }

    @Test
    public void testCompressMultiplePoints() {
        List<DataPoint> points = List.of(
            new DataPoint(1L, 1234567890L, 123.45),
            new DataPoint(2L, 1234567891L, 234.56),
            new DataPoint(3L, 1234567892L, 345.67)
        );
        byte[] compressed = compressor.compress(points);
        
        // Each point should take 24 bytes (8+8+8), so 3 points = 72 bytes
        assertEquals(72, compressed.length);
    }

    @Test
    public void testCompressEmptyList() {
        List<DataPoint> points = new ArrayList<>();
        byte[] compressed = compressor.compress(points);
        
        assertEquals(0, compressed.length);
    }

    @Test
    public void testCompressNullList() {
        byte[] compressed = compressor.compress(null);
        
        assertEquals(0, compressed.length);
    }

    @Test
    public void testDecompressSinglePoint() {
        List<DataPoint> originalPoints = List.of(new DataPoint(1L, 1234567890L, 123.45));
        byte[] compressed = compressor.compress(originalPoints);
        List<DataPoint> decompressed = compressor.decompress(compressed);
        
        assertEquals(1, decompressed.size());
        assertEquals(1L, decompressed.get(0).getSeriesId());
        assertEquals(1234567890L, decompressed.get(0).getTimestamp());
        assertEquals(123.45, decompressed.get(0).getValue(), 0.001);
    }

    @Test
    public void testDecompressMultiplePoints() {
        List<DataPoint> originalPoints = List.of(
            new DataPoint(1L, 1234567890L, 123.45),
            new DataPoint(2L, 1234567891L, 234.56),
            new DataPoint(3L, 1234567892L, 345.67)
        );
        byte[] compressed = compressor.compress(originalPoints);
        List<DataPoint> decompressed = compressor.decompress(compressed);
        
        assertEquals(3, decompressed.size());
        
        assertEquals(1L, decompressed.get(0).getSeriesId());
        assertEquals(1234567890L, decompressed.get(0).getTimestamp());
        assertEquals(123.45, decompressed.get(0).getValue(), 0.001);
        
        assertEquals(2L, decompressed.get(1).getSeriesId());
        assertEquals(1234567891L, decompressed.get(1).getTimestamp());
        assertEquals(234.56, decompressed.get(1).getValue(), 0.001);
        
        assertEquals(3L, decompressed.get(2).getSeriesId());
        assertEquals(1234567892L, decompressed.get(2).getTimestamp());
        assertEquals(345.67, decompressed.get(2).getValue(), 0.001);
    }

    @Test
    public void testDecompressEmptyData() {
        List<DataPoint> decompressed = compressor.decompress(new byte[0]);
        
        assertTrue(decompressed.isEmpty());
    }

    @Test
    public void testDecompressNullData() {
        List<DataPoint> decompressed = compressor.decompress(null);
        
        assertTrue(decompressed.isEmpty());
    }

    @Test
    public void testCompressDecompressRoundTrip() {
        List<DataPoint> originalPoints = List.of(
            new DataPoint(100L, 1000000000L, 10.5),
            new DataPoint(200L, 1000000001L, 20.7),
            new DataPoint(300L, 1000000002L, 30.9),
            new DataPoint(400L, 1000000003L, 40.1)
        );
        
        byte[] compressed = compressor.compress(originalPoints);
        List<DataPoint> decompressed = compressor.decompress(compressed);
        
        assertEquals(originalPoints.size(), decompressed.size());
        
        for (int i = 0; i < originalPoints.size(); i++) {
            assertEquals(originalPoints.get(i).getSeriesId(), decompressed.get(i).getSeriesId());
            assertEquals(originalPoints.get(i).getTimestamp(), decompressed.get(i).getTimestamp());
            assertEquals(originalPoints.get(i).getValue(), decompressed.get(i).getValue(), 0.001);
        }
    }

    @Test
    public void testDecompressIncompleteData() {
        // Create a single point, compress it, then truncate to simulate incomplete data
        List<DataPoint> originalPoints = List.of(new DataPoint(1L, 1234567890L, 123.45));
        byte[] compressed = compressor.compress(originalPoints);
        
        // Truncate to 12 bytes (half of a complete point) - should not cause errors
        byte[] truncated = new byte[12];
        System.arraycopy(compressed, 0, truncated, 0, 12);
        
        List<DataPoint> decompressed = compressor.decompress(truncated);
        
        // Should not decompress any complete points
        assertTrue(decompressed.isEmpty());
    }
}