package com.kafkaautoscaler.model;

import com.fasterxml.jackson.annotation.JsonProperty;

public class MetricsConfig {
    @JsonProperty("consumerLag")
    private MetricConfig consumerLag;
    
    @JsonProperty("messageRate")
    private MetricConfig messageRate;
    
    @JsonProperty("partitionUtilization")
    private MetricConfig partitionUtilization;
    
    public MetricsConfig() {
    }
    
    public MetricConfig getConsumerLag() {
        return consumerLag;
    }
    
    public void setConsumerLag(MetricConfig consumerLag) {
        this.consumerLag = consumerLag;
    }
    
    public MetricConfig getMessageRate() {
        return messageRate;
    }
    
    public void setMessageRate(MetricConfig messageRate) {
        this.messageRate = messageRate;
    }
    
    public MetricConfig getPartitionUtilization() {
        return partitionUtilization;
    }
    
    public void setPartitionUtilization(MetricConfig partitionUtilization) {
        this.partitionUtilization = partitionUtilization;
    }
}

