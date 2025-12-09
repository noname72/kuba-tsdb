package com.kuba.tsdb.model;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

public class TimeRangeTest {

    @Test
    public void testTimeRangeCreation() {
        // Test parameterized constructor
        TimeRange range = new TimeRange(100L, 200L);
        
        assertEquals(100L, range.getStart());
        assertEquals(200L, range.getEnd());
    }

    @Test
    public void testTimeRangeDefaultConstructor() {
        // Test default constructor
        TimeRange range = new TimeRange();
        
        // Set values after creation
        range.setStart(50L);
        range.setEnd(150L);
        
        assertEquals(50L, range.getStart());
        assertEquals(150L, range.getEnd());
    }

    @Test
    public void testContainsWithinRange() {
        TimeRange range = new TimeRange(100L, 200L);
        
        // Test timestamps within range
        assertTrue(range.contains(100L)); // start boundary
        assertTrue(range.contains(150L)); // middle
        assertTrue(range.contains(200L)); // end boundary
    }

    @Test
    public void testContainsOutsideRange() {
        TimeRange range = new TimeRange(100L, 200L);
        
        // Test timestamps outside range
        assertFalse(range.contains(99L));  // just before start
        assertFalse(range.contains(201L)); // just after end
        assertFalse(range.contains(50L));  // well before start
        assertFalse(range.contains(250L)); // well after end
    }

    @Test
    public void testGetDuration() {
        TimeRange range = new TimeRange(100L, 200L);
        assertEquals(100L, range.getDuration());
        
        TimeRange zeroDuration = new TimeRange(100L, 100L);
        assertEquals(0L, zeroDuration.getDuration());
        
        TimeRange negativeDuration = new TimeRange(200L, 100L);
        assertEquals(-100L, negativeDuration.getDuration());
    }

    @Test
    public void testToString() {
        TimeRange range = new TimeRange(100L, 200L);
        String toStringResult = range.toString();
        
        assertTrue(toStringResult.contains("TimeRange{"));
        assertTrue(toStringResult.contains("start=100"));
        assertTrue(toStringResult.contains("end=200"));
    }
}