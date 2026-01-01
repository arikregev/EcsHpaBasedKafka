package com.kafkaautoscaler.service;

import io.quarkus.logging.Log;
import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;

@ApplicationScoped
public class StartupObserver {
    
    @Inject
    ConfigurationService configurationService;
    
    @Inject
    KafkaMonitorService kafkaMonitorService;
    
    void onStart(@Observes StartupEvent ev) {
        Log.info("Initializing Kafka Autoscaler...");
        
        // Load configuration
        configurationService.loadConfiguration();
        
        // Initialize Kafka monitor
        try {
            kafkaMonitorService.initialize();
            Log.info("Kafka Autoscaler initialized successfully");
        } catch (Exception e) {
            Log.errorf(e, "Failed to initialize Kafka Autoscaler");
            throw new RuntimeException("Failed to initialize", e);
        }
    }
}

