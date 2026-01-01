package com.kafkaautoscaler.model;

import com.fasterxml.jackson.annotation.JsonProperty;

public class KafkaConfig {
    @JsonProperty("brokers")
    private String brokers;
    
    @JsonProperty("consumerGroup")
    private String consumerGroup;
    
    @JsonProperty("tls")
    private TlsConfig tls;
    
    @JsonProperty("sasl")
    private SaslConfig sasl;
    
    public KafkaConfig() {
    }
    
    public String getBrokers() {
        return brokers;
    }
    
    public void setBrokers(String brokers) {
        this.brokers = brokers;
    }
    
    public String getConsumerGroup() {
        return consumerGroup;
    }
    
    public void setConsumerGroup(String consumerGroup) {
        this.consumerGroup = consumerGroup;
    }
    
    public TlsConfig getTls() {
        return tls;
    }
    
    public void setTls(TlsConfig tls) {
        this.tls = tls;
    }
    
    public SaslConfig getSasl() {
        return sasl;
    }
    
    public void setSasl(SaslConfig sasl) {
        this.sasl = sasl;
    }
}

