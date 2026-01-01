package com.kafkaautoscaler.service;

import com.kafkaautoscaler.model.ServiceConfig;
import com.kafkaautoscaler.model.TopicConfig;
import com.kafkaautoscaler.model.TopicMetrics;
import io.quarkus.logging.Log;
import io.quarkus.scheduler.Scheduled;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.util.ArrayList;
import java.util.List;

@ApplicationScoped
public class AutoscalerScheduler {
    
    @Inject
    ConfigurationService configurationService;
    
    @Inject
    KafkaMonitorService kafkaMonitorService;
    
    @Inject
    MetricsCalculator metricsCalculator;
    
    @Inject
    KubernetesScaler kubernetesScaler;
    
    @Scheduled(every = "{app.polling.interval:30s}")
    void monitorAndScale() {
        try {
            Log.debug("Starting autoscaling cycle");
            
            List<ServiceConfig> services = configurationService.getServices();
            if (services == null || services.isEmpty()) {
                Log.warn("No services configured for autoscaling");
                return;
            }
            
            for (ServiceConfig serviceConfig : services) {
                try {
                    processService(serviceConfig);
                } catch (Exception e) {
                    Log.errorf(e, "Error processing service %s", serviceConfig.getName());
                }
            }
            
            Log.debug("Completed autoscaling cycle");
        } catch (Exception e) {
            Log.errorf(e, "Error in autoscaling cycle");
        }
    }
    
    private void processService(ServiceConfig serviceConfig) {
        String serviceName = serviceConfig.getName();
        Log.debugf("Processing service: %s", serviceName);
        
        // Collect metrics for all topics
        List<TopicMetrics> topicMetrics = new ArrayList<>();
        for (TopicConfig topicConfig : serviceConfig.getTopics()) {
            try {
                TopicMetrics metrics = kafkaMonitorService.collectMetrics(topicConfig);
                topicMetrics.add(metrics);
                Log.debugf("Collected metrics for topic %s: maxLag=%d, maxRate=%.2f, maxUtil=%.2f",
                    topicConfig.getName(), metrics.getMaxLag(), 
                    metrics.getMaxMessageRate(), metrics.getMaxPartitionUtilization());
            } catch (Exception e) {
                Log.errorf(e, "Failed to collect metrics for topic %s", topicConfig.getName());
            }
        }
        
        if (topicMetrics.isEmpty()) {
            Log.warnf("No metrics collected for service %s", serviceName);
            return;
        }
        
        // Get current replica count
        int currentReplicas = kubernetesScaler.getCurrentReplicas(serviceConfig);
        
        // Calculate target replicas
        int targetReplicas = metricsCalculator.calculateTargetReplicas(
            serviceName, currentReplicas, topicMetrics);
        
        // Check if scaling is needed
        if (metricsCalculator.shouldScale(serviceName, currentReplicas, targetReplicas)) {
            // Scale the deployment
            boolean scaled = kubernetesScaler.scaleDeployment(serviceConfig, targetReplicas);
            if (scaled) {
                Log.infof("Successfully scaled service %s to %d replicas", 
                    serviceName, targetReplicas);
            } else {
                Log.warnf("Failed to scale service %s", serviceName);
            }
        } else {
            Log.debugf("No scaling needed for service %s (current=%d, target=%d)", 
                serviceName, currentReplicas, targetReplicas);
        }
    }
}

