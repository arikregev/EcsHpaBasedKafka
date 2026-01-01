package com.kafkaautoscaler.model;

import com.fasterxml.jackson.annotation.JsonProperty;

public class MetricConfig {
    @JsonProperty("enabled")
    private Boolean enabled = true;
    
    @JsonProperty("threshold")
    private Double threshold = 1000.0;
    
    @JsonProperty("weight")
    private Double weight = 1.0;
    
    public MetricConfig() {
    }
    
    public Boolean getEnabled() {
        return enabled != null ? enabled : true;
    }
    
    public void setEnabled(Boolean enabled) {
        this.enabled = enabled;
    }
    
    public Double getThreshold() {
        return threshold;
    }
    
    public void setThreshold(Double threshold) {
        this.threshold = threshold;
    }
    
    public Double getWeight() {
        return weight != null ? weight : 1.0;
    }
    
    public void setWeight(Double weight) {
        this.weight = weight;
    }
}

