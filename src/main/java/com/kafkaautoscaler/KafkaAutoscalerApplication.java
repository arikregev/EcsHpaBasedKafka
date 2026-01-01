package com.kafkaautoscaler;

import jakarta.ws.rs.ApplicationPath;
import jakarta.ws.rs.core.Application;

@ApplicationPath("/")
public class KafkaAutoscalerApplication extends Application {
    // Quarkus automatically discovers JAX-RS resources
}

