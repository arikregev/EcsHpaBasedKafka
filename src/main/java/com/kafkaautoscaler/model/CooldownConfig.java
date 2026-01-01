package com.kafkaautoscaler.model;

import com.fasterxml.jackson.annotation.JsonProperty;

public class CooldownConfig {
    @JsonProperty("scaleUp")
    private Integer scaleUp = 60; // seconds
    
    @JsonProperty("scaleDown")
    private Integer scaleDown = 300; // seconds
    
    public CooldownConfig() {
    }
    
    public Integer getScaleUp() {
        return scaleUp;
    }
    
    public void setScaleUp(Integer scaleUp) {
        this.scaleUp = scaleUp;
    }
    
    public Integer getScaleDown() {
        return scaleDown;
    }
    
    public void setScaleDown(Integer scaleDown) {
        this.scaleDown = scaleDown;
    }
}

