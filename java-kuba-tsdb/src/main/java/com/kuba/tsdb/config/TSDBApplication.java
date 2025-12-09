package com.kuba.tsdb.config;

import jakarta.ws.rs.ApplicationPath;
import jakarta.ws.rs.core.Application;
import java.util.HashSet;
import java.util.Set;

@ApplicationPath("/v1")
public class TSDBApplication extends Application {
    
    @Override
    public Set<Class<?>> getClasses() {
        Set<Class<?>> classes = new HashSet<>();
        
        // Register REST endpoints
        classes.add(com.kuba.tsdb.api.WriteResource.class);
        classes.add(com.kuba.tsdb.api.QueryResource.class);
        classes.add(com.kuba.tsdb.api.SeriesResource.class);
        classes.add(com.kuba.tsdb.api.StatsResource.class);
        classes.add(com.kuba.tsdb.api.HealthResource.class);
        
        return classes;
    }
}