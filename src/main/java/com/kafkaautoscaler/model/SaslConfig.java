package com.kafkaautoscaler.model;

import com.fasterxml.jackson.annotation.JsonProperty;

public class SaslConfig {
    @JsonProperty("enabled")
    private Boolean enabled = false;
    
    @JsonProperty("mechanism")
    private String mechanism = "PLAIN";
    
    @JsonProperty("username")
    private String username;
    
    @JsonProperty("password")
    private String password;
    
    public Boolean getEnabled() {
        return enabled != null ? enabled : false;
    }
    
    public void setEnabled(Boolean enabled) {
        this.enabled = enabled;
    }
    
    public String getMechanism() {
        return mechanism;
    }
    
    public void setMechanism(String mechanism) {
        this.mechanism = mechanism;
    }
    
    public String getUsername() {
        return username;
    }
    
    public void setUsername(String username) {
        this.username = username;
    }
    
    public String getPassword() {
        return password;
    }
    
    public void setPassword(String password) {
        this.password = password;
    }
}

