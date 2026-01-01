package com.kafkaautoscaler.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import java.util.Map;

public class ServiceConfig {
    @JsonProperty("name")
    private String name;
    
    @JsonProperty("deploymentName")
    private String deploymentName;
    
    @JsonProperty("namespace")
    private String namespace;
    
    @JsonProperty("topics")
    private List<TopicConfig> topics;
    
    @JsonProperty("scaling")
    private ScalingConfig scaling;
    
    public ServiceConfig() {
    }
    
    public String getName() {
        return name;
    }
    
    public void setName(String name) {
        this.name = name;
    }
    
    public String getDeploymentName() {
        return deploymentName != null ? deploymentName : name;
    }
    
    public void setDeploymentName(String deploymentName) {
        this.deploymentName = deploymentName;
    }
    
    public String getNamespace() {
        return namespace;
    }
    
    public void setNamespace(String namespace) {
        this.namespace = namespace;
    }
    
    public List<TopicConfig> getTopics() {
        return topics;
    }
    
    public void setTopics(List<TopicConfig> topics) {
        this.topics = topics;
    }
    
    public ScalingConfig getScaling() {
        return scaling;
    }
    
    public void setScaling(ScalingConfig scaling) {
        this.scaling = scaling;
    }
}

