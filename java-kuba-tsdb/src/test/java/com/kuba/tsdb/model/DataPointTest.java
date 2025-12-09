package com.kuba.tsdb.model;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

public class DataPointTest {

    @Test
    public void testDataPointCreation() {
        // Test parameterized constructor
        DataPoint point = new DataPoint(1L, 1234567890L, 123.45);
        
        assertEquals(1L, point.getSeriesId());
        assertEquals(1234567890L, point.getTimestamp());
        assertEquals(123.45, point.getValue(), 0.001);
    }

    @Test
    public void testDataPointDefaultConstructor() {
        // Test default constructor
        DataPoint point = new DataPoint();
        
        // Set values after creation
        point.setSeriesId(2L);
        point.setTimestamp(987654321L);
        point.setValue(456.78);
        
        assertEquals(2L, point.getSeriesId());
        assertEquals(987654321L, point.getTimestamp());
        assertEquals(456.78, point.getValue(), 0.001);
    }

    @Test
    public void testDataPointToString() {
        DataPoint point = new DataPoint(1L, 1234567890L, 123.45);
        String toStringResult = point.toString();
        
        assertTrue(toStringResult.contains("DataPoint{"));
        assertTrue(toStringResult.contains("seriesId=1"));
        assertTrue(toStringResult.contains("timestamp=1234567890"));
        assertTrue(toStringResult.contains("value=123.45"));
    }
}