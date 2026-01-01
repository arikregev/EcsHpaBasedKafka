package com.kafkaautoscaler.model;

import com.fasterxml.jackson.annotation.JsonProperty;

public class ScalingConfig {
    @JsonProperty("minReplicas")
    private Integer minReplicas = 1;
    
    @JsonProperty("maxReplicas")
    private Integer maxReplicas = 10;
    
    @JsonProperty("behavior")
    private String behavior = "or"; // "or" or "and"
    
    @JsonProperty("metrics")
    private MetricsConfig metrics;
    
    @JsonProperty("cooldown")
    private CooldownConfig cooldown;
    
    @JsonProperty("pollingInterval")
    private Integer pollingInterval = 30; // seconds
    
    public ScalingConfig() {
    }
    
    public Integer getMinReplicas() {
        return minReplicas;
    }
    
    public void setMinReplicas(Integer minReplicas) {
        this.minReplicas = minReplicas;
    }
    
    public Integer getMaxReplicas() {
        return maxReplicas;
    }
    
    public void setMaxReplicas(Integer maxReplicas) {
        this.maxReplicas = maxReplicas;
    }
    
    public String getBehavior() {
        return behavior;
    }
    
    public void setBehavior(String behavior) {
        this.behavior = behavior;
    }
    
    public MetricsConfig getMetrics() {
        return metrics;
    }
    
    public void setMetrics(MetricsConfig metrics) {
        this.metrics = metrics;
    }
    
    public CooldownConfig getCooldown() {
        return cooldown;
    }
    
    public void setCooldown(CooldownConfig cooldown) {
        this.cooldown = cooldown;
    }
    
    public Integer getPollingInterval() {
        return pollingInterval;
    }
    
    public void setPollingInterval(Integer pollingInterval) {
        this.pollingInterval = pollingInterval;
    }
}

