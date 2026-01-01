package com.kafkaautoscaler.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public class AppConfig {
    @JsonProperty("kafka")
    private KafkaConfig kafka;
    
    @JsonProperty("services")
    private List<ServiceConfig> services;
    
    public AppConfig() {
    }
    
    public KafkaConfig getKafka() {
        return kafka;
    }
    
    public void setKafka(KafkaConfig kafka) {
        this.kafka = kafka;
    }
    
    public List<ServiceConfig> getServices() {
        return services;
    }
    
    public void setServices(List<ServiceConfig> services) {
        this.services = services;
    }
}

