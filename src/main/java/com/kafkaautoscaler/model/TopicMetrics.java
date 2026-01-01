package com.kafkaautoscaler.model;

import java.util.Map;

public class TopicMetrics {
    private String topicName;
    private String consumerGroup;
    private Map<Integer, Long> partitionLag; // partition -> lag
    private Map<Integer, Double> messageRate; // partition -> messages per second
    private Map<Integer, Double> partitionUtilization; // partition -> utilization percentage
    private long timestamp;
    
    public TopicMetrics() {
        this.timestamp = System.currentTimeMillis();
    }
    
    public String getTopicName() {
        return topicName;
    }
    
    public void setTopicName(String topicName) {
        this.topicName = topicName;
    }
    
    public String getConsumerGroup() {
        return consumerGroup;
    }
    
    public void setConsumerGroup(String consumerGroup) {
        this.consumerGroup = consumerGroup;
    }
    
    public Map<Integer, Long> getPartitionLag() {
        return partitionLag;
    }
    
    public void setPartitionLag(Map<Integer, Long> partitionLag) {
        this.partitionLag = partitionLag;
    }
    
    public Map<Integer, Double> getMessageRate() {
        return messageRate;
    }
    
    public void setMessageRate(Map<Integer, Double> messageRate) {
        this.messageRate = messageRate;
    }
    
    public Map<Integer, Double> getPartitionUtilization() {
        return partitionUtilization;
    }
    
    public void setPartitionUtilization(Map<Integer, Double> partitionUtilization) {
        this.partitionUtilization = partitionUtilization;
    }
    
    public long getTimestamp() {
        return timestamp;
    }
    
    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }
    
    public long getMaxLag() {
        return partitionLag != null && !partitionLag.isEmpty() 
            ? partitionLag.values().stream().mapToLong(Long::longValue).max().orElse(0L)
            : 0L;
    }
    
    public double getMaxMessageRate() {
        return messageRate != null && !messageRate.isEmpty()
            ? messageRate.values().stream().mapToDouble(Double::doubleValue).max().orElse(0.0)
            : 0.0;
    }
    
    public double getMaxPartitionUtilization() {
        return partitionUtilization != null && !partitionUtilization.isEmpty()
            ? partitionUtilization.values().stream().mapToDouble(Double::doubleValue).max().orElse(0.0)
            : 0.0;
    }
}

