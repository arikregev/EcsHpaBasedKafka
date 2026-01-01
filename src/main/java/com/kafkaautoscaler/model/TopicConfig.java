package com.kafkaautoscaler.model;

import com.fasterxml.jackson.annotation.JsonProperty;

public class TopicConfig {
    @JsonProperty("name")
    private String name;
    
    @JsonProperty("consumerGroup")
    private String consumerGroup;
    
    public TopicConfig() {
    }
    
    public TopicConfig(String name, String consumerGroup) {
        this.name = name;
        this.consumerGroup = consumerGroup;
    }
    
    public String getName() {
        return name;
    }
    
    public void setName(String name) {
        this.name = name;
    }
    
    public String getConsumerGroup() {
        return consumerGroup;
    }
    
    public void setConsumerGroup(String consumerGroup) {
        this.consumerGroup = consumerGroup;
    }
}

