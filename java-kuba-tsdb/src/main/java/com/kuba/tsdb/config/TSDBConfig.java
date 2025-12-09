package com.kuba.tsdb.config;

import java.util.Properties;

/**
 * Configuration class for the Kuba TSDB
 */
public class TSDBConfig {
    private String dataDir = "/var/lib/tsdb";
    private String redisUrl = "redis://localhost:6379";
    private boolean redisEnabled = false;
    private int listenPort = 8090;
    private String listenHost = "0.0.0.0";
    private long maxChunkSize = 1048576; // 1MB
    private int bufferMaxPoints = 1000;
    private long bufferMaxDurationMs = 60000; // 1 minute
    private long bufferMaxSizeBytes = 1048576; // 1MB
    private int maxBatchSize = 100000;
    private int retentionDays = 30;
    
    public TSDBConfig() {
        // Load from system properties or environment variables
        loadFromProperties();
    }
    
    private void loadFromProperties() {
        Properties props = System.getProperties();
        
        String dataDirProp = props.getProperty("tsdb.data.dir");
        if (dataDirProp != null) {
            this.dataDir = dataDirProp;
        }
        
        String redisUrlProp = props.getProperty("tsdb.redis.url");
        if (redisUrlProp != null) {
            this.redisUrl = redisUrlProp;
        }
        
        String redisEnabledProp = props.getProperty("tsdb.redis.enabled");
        if (redisEnabledProp != null) {
            this.redisEnabled = Boolean.parseBoolean(redisEnabledProp);
        }
        
        String portProp = props.getProperty("tsdb.listen.port");
        if (portProp != null) {
            try {
                this.listenPort = Integer.parseInt(portProp);
            } catch (NumberFormatException e) {
                // Use default
            }
        }
        
        String hostProp = props.getProperty("tsdb.listen.host");
        if (hostProp != null) {
            this.listenHost = hostProp;
        }
    }
    
    // Getters and setters
    public String getDataDir() {
        return dataDir;
    }
    
    public void setDataDir(String dataDir) {
        this.dataDir = dataDir;
    }
    
    public String getRedisUrl() {
        return redisUrl;
    }
    
    public void setRedisUrl(String redisUrl) {
        this.redisUrl = redisUrl;
    }
    
    public boolean isRedisEnabled() {
        return redisEnabled;
    }
    
    public void setRedisEnabled(boolean redisEnabled) {
        this.redisEnabled = redisEnabled;
    }
    
    public int getListenPort() {
        return listenPort;
    }
    
    public void setListenPort(int listenPort) {
        this.listenPort = listenPort;
    }
    
    public String getListenHost() {
        return listenHost;
    }
    
    public void setListenHost(String listenHost) {
        this.listenHost = listenHost;
    }
    
    public long getMaxChunkSize() {
        return maxChunkSize;
    }
    
    public void setMaxChunkSize(long maxChunkSize) {
        this.maxChunkSize = maxChunkSize;
    }
    
    public int getBufferMaxPoints() {
        return bufferMaxPoints;
    }
    
    public void setBufferMaxPoints(int bufferMaxPoints) {
        this.bufferMaxPoints = bufferMaxPoints;
    }
    
    public long getBufferMaxDurationMs() {
        return bufferMaxDurationMs;
    }
    
    public void setBufferMaxDurationMs(long bufferMaxDurationMs) {
        this.bufferMaxDurationMs = bufferMaxDurationMs;
    }
    
    public long getBufferMaxSizeBytes() {
        return bufferMaxSizeBytes;
    }
    
    public void setBufferMaxSizeBytes(long bufferMaxSizeBytes) {
        this.bufferMaxSizeBytes = bufferMaxSizeBytes;
    }
    
    public int getMaxBatchSize() {
        return maxBatchSize;
    }
    
    public void setMaxBatchSize(int maxBatchSize) {
        this.maxBatchSize = maxBatchSize;
    }
    
    public int getRetentionDays() {
        return retentionDays;
    }
    
    public void setRetentionDays(int retentionDays) {
        this.retentionDays = retentionDays;
    }
}