package com.kafkaautoscaler.model;

import com.fasterxml.jackson.annotation.JsonProperty;

public class TlsConfig {
    @JsonProperty("enabled")
    private Boolean enabled = false;
    
    @JsonProperty("ca")
    private String ca;
    
    @JsonProperty("cert")
    private String cert;
    
    @JsonProperty("key")
    private String key;
    
    public Boolean getEnabled() {
        return enabled != null ? enabled : false;
    }
    
    public void setEnabled(Boolean enabled) {
        this.enabled = enabled;
    }
    
    public String getCa() {
        return ca;
    }
    
    public void setCa(String ca) {
        this.ca = ca;
    }
    
    public String getCert() {
        return cert;
    }
    
    public void setCert(String cert) {
        this.cert = cert;
    }
    
    public String getKey() {
        return key;
    }
    
    public void setKey(String key) {
        this.key = key;
    }
}

