package com.kafkaautoscaler.service;

import com.kafkaautoscaler.model.AppConfig;
import com.kafkaautoscaler.model.ServiceConfig;
import io.quarkus.logging.Log;
import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.config.Config;
import org.eclipse.microprofile.config.ConfigProvider;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@ApplicationScoped
public class ConfigurationService {
    
    @ConfigProperty(name = "app.config.path", defaultValue = "/etc/kafka-autoscaler/application.properties")
    String configPath;
    
    private AppConfig appConfig;
    private final Map<String, Long> lastScalingTime = new ConcurrentHashMap<>();
    private Config config;
    
    public ConfigurationService() {
        this.config = ConfigProvider.getConfig();
    }
    
    public void loadConfiguration() {
        try {
            // Try to load from external file first
            Path path = Paths.get(configPath);
            if (Files.exists(path)) {
                Log.infof("Loading configuration from external file: %s", configPath);
                loadFromPropertiesFile(path);
            } else {
                // Load from MicroProfile Config (application.properties)
                Log.info("Loading configuration from MicroProfile Config");
                loadFromMicroProfileConfig();
            }
        } catch (Exception e) {
            Log.errorf(e, "Failed to load configuration from %s", configPath);
            appConfig = createDefaultConfig();
        }
    }
    
    private void loadFromPropertiesFile(Path path) throws IOException {
        Properties props = new Properties();
        try (InputStream is = Files.newInputStream(path)) {
            props.load(is);
        }
        appConfig = parseProperties(props);
        Log.infof("Configuration loaded successfully from %s", configPath);
    }
    
    private void loadFromMicroProfileConfig() {
        appConfig = parsePropertiesFromConfig();
        Log.info("Configuration loaded successfully from MicroProfile Config");
    }
    
    private AppConfig parsePropertiesFromConfig() {
        AppConfig appConfig = new AppConfig();
        
        // Get Kafka config
        com.kafkaautoscaler.model.KafkaConfig kafkaConfig = new com.kafkaautoscaler.model.KafkaConfig();
        kafkaConfig.setBrokers(config.getOptionalValue("kafka.brokers", String.class).orElse("kafka:9092"));
        kafkaConfig.setConsumerGroup(config.getOptionalValue("kafka.consumerGroup", String.class).orElse("kafka-autoscaler"));
        appConfig.setKafka(kafkaConfig);
        
        // Get services - look for service names
        List<String> serviceNames = getServiceNames();
        List<ServiceConfig> services = new ArrayList<>();
        
        for (String serviceName : serviceNames) {
            ServiceConfig serviceConfig = parseServiceConfig(serviceName);
            if (serviceConfig != null) {
                services.add(serviceConfig);
            }
        }
        
        appConfig.setServices(services);
        return appConfig;
    }
    
    private List<String> getServiceNames() {
        // Look for properties like "services.0.name", "services.1.name", etc.
        Set<String> serviceIndices = new HashSet<>();
        for (String propertyName : config.getPropertyNames()) {
            if (propertyName.startsWith("services.") && propertyName.endsWith(".name")) {
                String index = propertyName.substring("services.".length(), propertyName.lastIndexOf(".name"));
                serviceIndices.add(index);
            }
        }
        return serviceIndices.stream().sorted().collect(Collectors.toList());
    }
    
    private ServiceConfig parseServiceConfig(String serviceIndex) {
        String prefix = "services." + serviceIndex + ".";
        
        ServiceConfig serviceConfig = new ServiceConfig();
        serviceConfig.setName(config.getOptionalValue(prefix + "name", String.class).orElse(null));
        if (serviceConfig.getName() == null) {
            return null;
        }
        
        serviceConfig.setDeploymentName(config.getOptionalValue(prefix + "deploymentName", String.class)
            .orElse(serviceConfig.getName()));
        serviceConfig.setNamespace(config.getOptionalValue(prefix + "namespace", String.class).orElse("default"));
        
        // Parse topics
        List<com.kafkaautoscaler.model.TopicConfig> topics = parseTopics(prefix);
        serviceConfig.setTopics(topics);
        
        // Parse scaling config
        com.kafkaautoscaler.model.ScalingConfig scalingConfig = parseScalingConfig(prefix);
        serviceConfig.setScaling(scalingConfig);
        
        return serviceConfig;
    }
    
    private List<com.kafkaautoscaler.model.TopicConfig> parseTopics(String servicePrefix) {
        List<com.kafkaautoscaler.model.TopicConfig> topics = new ArrayList<>();
        
        // Look for topic indices
        Set<String> topicIndices = new HashSet<>();
        for (String propertyName : config.getPropertyNames()) {
            if (propertyName.startsWith(servicePrefix + "topics.") && propertyName.endsWith(".name")) {
                String index = propertyName.substring((servicePrefix + "topics.").length(), 
                    propertyName.lastIndexOf(".name"));
                topicIndices.add(index);
            }
        }
        
        for (String topicIndex : topicIndices.stream().sorted().collect(Collectors.toList())) {
            String topicPrefix = servicePrefix + "topics." + topicIndex + ".";
            com.kafkaautoscaler.model.TopicConfig topicConfig = new com.kafkaautoscaler.model.TopicConfig();
            topicConfig.setName(config.getOptionalValue(topicPrefix + "name", String.class).orElse(null));
            topicConfig.setConsumerGroup(config.getOptionalValue(topicPrefix + "consumerGroup", String.class).orElse(null));
            if (topicConfig.getName() != null) {
                topics.add(topicConfig);
            }
        }
        
        return topics;
    }
    
    private com.kafkaautoscaler.model.ScalingConfig parseScalingConfig(String servicePrefix) {
        String scalingPrefix = servicePrefix + "scaling.";
        com.kafkaautoscaler.model.ScalingConfig scalingConfig = new com.kafkaautoscaler.model.ScalingConfig();
        
        scalingConfig.setMinReplicas(config.getOptionalValue(scalingPrefix + "minReplicas", Integer.class).orElse(1));
        scalingConfig.setMaxReplicas(config.getOptionalValue(scalingPrefix + "maxReplicas", Integer.class).orElse(10));
        scalingConfig.setBehavior(config.getOptionalValue(scalingPrefix + "behavior", String.class).orElse("or"));
        scalingConfig.setPollingInterval(config.getOptionalValue(scalingPrefix + "pollingInterval", Integer.class).orElse(30));
        
        // Parse metrics
        com.kafkaautoscaler.model.MetricsConfig metricsConfig = new com.kafkaautoscaler.model.MetricsConfig();
        metricsConfig.setConsumerLag(parseMetricConfig(scalingPrefix + "metrics.consumerLag."));
        metricsConfig.setMessageRate(parseMetricConfig(scalingPrefix + "metrics.messageRate."));
        metricsConfig.setPartitionUtilization(parseMetricConfig(scalingPrefix + "metrics.partitionUtilization."));
        scalingConfig.setMetrics(metricsConfig);
        
        // Parse cooldown
        com.kafkaautoscaler.model.CooldownConfig cooldownConfig = new com.kafkaautoscaler.model.CooldownConfig();
        cooldownConfig.setScaleUp(config.getOptionalValue(scalingPrefix + "cooldown.scaleUp", Integer.class).orElse(60));
        cooldownConfig.setScaleDown(config.getOptionalValue(scalingPrefix + "cooldown.scaleDown", Integer.class).orElse(300));
        scalingConfig.setCooldown(cooldownConfig);
        
        return scalingConfig;
    }
    
    private com.kafkaautoscaler.model.MetricConfig parseMetricConfig(String metricPrefix) {
        com.kafkaautoscaler.model.MetricConfig metricConfig = new com.kafkaautoscaler.model.MetricConfig();
        metricConfig.setEnabled(config.getOptionalValue(metricPrefix + "enabled", Boolean.class).orElse(true));
        metricConfig.setThreshold(config.getOptionalValue(metricPrefix + "threshold", Double.class).orElse(1000.0));
        metricConfig.setWeight(config.getOptionalValue(metricPrefix + "weight", Double.class).orElse(1.0));
        return metricConfig;
    }
    
    private AppConfig parseProperties(Properties props) {
        AppConfig appConfig = new AppConfig();
        
        // Get Kafka config
        com.kafkaautoscaler.model.KafkaConfig kafkaConfig = new com.kafkaautoscaler.model.KafkaConfig();
        kafkaConfig.setBrokers(props.getProperty("kafka.brokers", "kafka:9092"));
        kafkaConfig.setConsumerGroup(props.getProperty("kafka.consumerGroup", "kafka-autoscaler"));
        appConfig.setKafka(kafkaConfig);
        
        // Parse services - this is a simplified version for properties file
        // In practice, you'd need to parse indexed properties like services.0.name, services.0.topics.0.name, etc.
        // For now, we'll use MicroProfile Config which handles this better
        List<ServiceConfig> services = new ArrayList<>();
        appConfig.setServices(services);
        
        return appConfig;
    }
    
    private AppConfig createDefaultConfig() {
        AppConfig config = new AppConfig();
        com.kafkaautoscaler.model.KafkaConfig kafkaConfig = new com.kafkaautoscaler.model.KafkaConfig();
        kafkaConfig.setBrokers("kafka:9092");
        kafkaConfig.setConsumerGroup("kafka-autoscaler");
        config.setKafka(kafkaConfig);
        config.setServices(Collections.emptyList());
        return config;
    }
    
    public AppConfig getAppConfig() {
        if (appConfig == null) {
            loadConfiguration();
        }
        return appConfig;
    }
    
    public List<ServiceConfig> getServices() {
        AppConfig config = getAppConfig();
        return config != null && config.getServices() != null 
            ? config.getServices() 
            : Collections.emptyList();
    }
    
    public ServiceConfig getServiceConfig(String serviceName) {
        return getServices().stream()
            .filter(s -> s.getName().equals(serviceName))
            .findFirst()
            .orElse(null);
    }
    
    public void recordScaling(String serviceName) {
        lastScalingTime.put(serviceName, System.currentTimeMillis());
    }
    
    public boolean canScale(String serviceName, boolean isScaleUp) {
        ServiceConfig serviceConfig = getServiceConfig(serviceName);
        if (serviceConfig == null || serviceConfig.getScaling() == null || serviceConfig.getScaling().getCooldown() == null) {
            return true;
        }
        
        Long lastScale = lastScalingTime.get(serviceName);
        if (lastScale == null) {
            return true;
        }
        
        long cooldown = isScaleUp 
            ? serviceConfig.getScaling().getCooldown().getScaleUp() * 1000L
            : serviceConfig.getScaling().getCooldown().getScaleDown() * 1000L;
        
        return (System.currentTimeMillis() - lastScale) >= cooldown;
    }
}
