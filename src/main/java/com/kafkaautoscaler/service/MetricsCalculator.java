package com.kafkaautoscaler.service;

import com.kafkaautoscaler.model.MetricConfig;
import com.kafkaautoscaler.model.MetricsConfig;
import com.kafkaautoscaler.model.ScalingConfig;
import com.kafkaautoscaler.model.TopicMetrics;
import io.quarkus.logging.Log;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.util.List;
import java.util.stream.Collectors;

@ApplicationScoped
public class MetricsCalculator {
    
    @Inject
    ConfigurationService configurationService;
    
    public int calculateTargetReplicas(String serviceName, int currentReplicas, List<TopicMetrics> topicMetrics) {
        var serviceConfig = configurationService.getServiceConfig(serviceName);
        if (serviceConfig == null || serviceConfig.getScaling() == null) {
            Log.warnf("No scaling configuration found for service %s", serviceName);
            return currentReplicas;
        }
        
        ScalingConfig scaling = serviceConfig.getScaling();
        MetricsConfig metricsConfig = scaling.getMetrics();
        
        // Calculate scale factor based on metrics
        double scaleFactor = calculateScaleFactor(topicMetrics, metricsConfig, scaling.getBehavior());
        
        // Calculate target replicas
        int targetReplicas = (int) Math.round(currentReplicas * scaleFactor);
        
        // Apply min/max constraints
        targetReplicas = Math.max(scaling.getMinReplicas(), Math.min(scaling.getMaxReplicas(), targetReplicas));
        
        Log.infof("Service %s: current=%d, scaleFactor=%.2f, target=%d (min=%d, max=%d)",
            serviceName, currentReplicas, scaleFactor, targetReplicas, 
            scaling.getMinReplicas(), scaling.getMaxReplicas());
        
        return targetReplicas;
    }
    
    private double calculateScaleFactor(List<TopicMetrics> topicMetrics, MetricsConfig metricsConfig, String behavior) {
        if (topicMetrics == null || topicMetrics.isEmpty()) {
            return 1.0; // No scaling needed
        }
        
        List<Double> scaleFactors = topicMetrics.stream()
            .map(metrics -> calculateTopicScaleFactor(metrics, metricsConfig))
            .collect(Collectors.toList());
        
        if (scaleFactors.isEmpty()) {
            return 1.0;
        }
        
        // Apply OR or AND logic
        if ("and".equalsIgnoreCase(behavior)) {
            // AND: All topics must indicate scaling need
            return scaleFactors.stream().mapToDouble(Double::doubleValue).min().orElse(1.0);
        } else {
            // OR: Scale based on maximum need (default)
            return scaleFactors.stream().mapToDouble(Double::doubleValue).max().orElse(1.0);
        }
    }
    
    private double calculateTopicScaleFactor(TopicMetrics metrics, MetricsConfig metricsConfig) {
        double maxFactor = 1.0;
        
        // Consumer Lag
        if (metricsConfig.getConsumerLag() != null && metricsConfig.getConsumerLag().getEnabled()) {
            MetricConfig lagConfig = metricsConfig.getConsumerLag();
            long maxLag = metrics.getMaxLag();
            if (maxLag > 0 && lagConfig.getThreshold() > 0) {
                double lagFactor = (maxLag / lagConfig.getThreshold()) * lagConfig.getWeight();
                maxFactor = Math.max(maxFactor, lagFactor);
            }
        }
        
        // Message Rate
        if (metricsConfig.getMessageRate() != null && metricsConfig.getMessageRate().getEnabled()) {
            MetricConfig rateConfig = metricsConfig.getMessageRate();
            double maxRate = metrics.getMaxMessageRate();
            if (maxRate > 0 && rateConfig.getThreshold() > 0) {
                double rateFactor = (maxRate / rateConfig.getThreshold()) * rateConfig.getWeight();
                maxFactor = Math.max(maxFactor, rateFactor);
            }
        }
        
        // Partition Utilization
        if (metricsConfig.getPartitionUtilization() != null && 
            metricsConfig.getPartitionUtilization().getEnabled()) {
            MetricConfig utilConfig = metricsConfig.getPartitionUtilization();
            double maxUtil = metrics.getMaxPartitionUtilization();
            if (maxUtil > 0 && utilConfig.getThreshold() > 0) {
                double utilFactor = (maxUtil / utilConfig.getThreshold()) * utilConfig.getWeight();
                maxFactor = Math.max(maxFactor, utilFactor);
            }
        }
        
        // Apply minimum scale factor (don't scale down too aggressively)
        return Math.max(0.5, maxFactor);
    }
    
    public boolean shouldScale(String serviceName, int currentReplicas, int targetReplicas) {
        // Only scale if difference is significant (at least 1 replica)
        int difference = Math.abs(targetReplicas - currentReplicas);
        return difference >= 1;
    }
}

