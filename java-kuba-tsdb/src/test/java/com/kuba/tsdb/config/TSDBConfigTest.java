package com.kuba.tsdb.config;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class TSDBConfigTest {

    private TSDBConfig config;

    @BeforeEach
    public void setUp() {
        config = new TSDBConfig();
    }

    @Test
    public void testDefaultValues() {
        // Test default values
        assertEquals("/var/lib/tsdb", config.getDataDir());
        assertEquals("redis://localhost:6379", config.getRedisUrl());
        assertFalse(config.isRedisEnabled());
        assertEquals(8090, config.getListenPort());
        assertEquals("0.0.0.0", config.getListenHost());
        assertEquals(1048576L, config.getMaxChunkSize()); // 1MB
        assertEquals(1000, config.getBufferMaxPoints());
        assertEquals(60000L, config.getBufferMaxDurationMs()); // 1 minute
        assertEquals(1048576L, config.getBufferMaxSizeBytes()); // 1MB
        assertEquals(100000, config.getMaxBatchSize());
        assertEquals(30, config.getRetentionDays());
    }

    @Test
    public void testSettersAndGetters() {
        // Test setting values via setters
        config.setDataDir("/tmp/tsdb");
        config.setRedisUrl("redis://test:6379");
        config.setRedisEnabled(true);
        config.setListenPort(9090);
        config.setListenHost("127.0.0.1");
        config.setMaxChunkSize(2097152L); // 2MB
        config.setBufferMaxPoints(2000);
        config.setBufferMaxDurationMs(120000L); // 2 minutes
        config.setBufferMaxSizeBytes(2097152L); // 2MB
        config.setMaxBatchSize(200000);
        config.setRetentionDays(60);
        
        assertEquals("/tmp/tsdb", config.getDataDir());
        assertEquals("redis://test:6379", config.getRedisUrl());
        assertTrue(config.isRedisEnabled());
        assertEquals(9090, config.getListenPort());
        assertEquals("127.0.0.1", config.getListenHost());
        assertEquals(2097152L, config.getMaxChunkSize());
        assertEquals(2000, config.getBufferMaxPoints());
        assertEquals(120000L, config.getBufferMaxDurationMs());
        assertEquals(2097152L, config.getBufferMaxSizeBytes());
        assertEquals(200000, config.getMaxBatchSize());
        assertEquals(60, config.getRetentionDays());
    }
}