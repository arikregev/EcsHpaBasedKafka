package com.kafkaautoscaler.service;

import com.kafkaautoscaler.model.KafkaConfig;
import com.kafkaautoscaler.model.TopicConfig;
import com.kafkaautoscaler.model.TopicMetrics;
import io.quarkus.logging.Log;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.apache.kafka.clients.admin.AdminClient;
import org.apache.kafka.clients.admin.AdminClientConfig;
import org.apache.kafka.clients.admin.ConsumerGroupDescription;
import org.apache.kafka.clients.admin.DescribeConsumerGroupsResult;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.TopicPartition;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.time.Duration;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.stream.Collectors;

@ApplicationScoped
public class KafkaMonitorService {
    
    @ConfigProperty(name = "kafka.brokers", defaultValue = "kafka:9092")
    String kafkaBrokers;
    
    @ConfigProperty(name = "kafka.consumerGroup", defaultValue = "kafka-autoscaler")
    String defaultConsumerGroup;
    
    @Inject
    ConfigurationService configurationService;
    
    private AdminClient adminClient;
    private final Map<String, TopicMetrics> metricsCache = new ConcurrentHashMap<>();
    private final Map<String, Long> lastMessageCount = new ConcurrentHashMap<>();
    private final Map<String, Long> lastMessageTime = new ConcurrentHashMap<>();
    
    public void initialize() {
        try {
            KafkaConfig kafkaConfig = configurationService.getAppConfig().getKafka();
            Properties props = new Properties();
            props.put(AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG, 
                kafkaConfig != null ? kafkaConfig.getBrokers() : kafkaBrokers);
            
            // Configure TLS if enabled
            if (kafkaConfig != null && kafkaConfig.getTls() != null && kafkaConfig.getTls().getEnabled()) {
                props.put("security.protocol", "SSL");
                // Additional TLS config would go here
            }
            
            // Configure SASL if enabled
            if (kafkaConfig != null && kafkaConfig.getSasl() != null && kafkaConfig.getSasl().getEnabled()) {
                props.put("security.protocol", "SASL_SSL");
                props.put("sasl.mechanism", kafkaConfig.getSasl().getMechanism());
                props.put("sasl.jaas.config", String.format(
                    "org.apache.kafka.common.security.plain.PlainLoginModule required username=\"%s\" password=\"%s\";",
                    kafkaConfig.getSasl().getUsername(),
                    kafkaConfig.getSasl().getPassword()
                ));
            }
            
            adminClient = AdminClient.create(props);
            Log.info("Kafka AdminClient initialized");
        } catch (Exception e) {
            Log.errorf(e, "Failed to initialize Kafka AdminClient");
            throw new RuntimeException("Failed to initialize Kafka", e);
        }
    }
    
    public TopicMetrics collectMetrics(TopicConfig topicConfig) {
        try {
            if (adminClient == null) {
                initialize();
            }
            
            TopicMetrics metrics = new TopicMetrics();
            metrics.setTopicName(topicConfig.getName());
            metrics.setConsumerGroup(topicConfig.getConsumerGroup());
            
            // Get consumer lag
            Map<Integer, Long> partitionLag = getConsumerLag(topicConfig);
            metrics.setPartitionLag(partitionLag);
            
            // Calculate message rate (simplified - tracks messages over time)
            Map<Integer, Double> messageRate = calculateMessageRate(topicConfig);
            metrics.setMessageRate(messageRate);
            
            // Partition utilization (simplified - based on lag vs threshold)
            Map<Integer, Double> partitionUtilization = calculatePartitionUtilization(topicConfig, partitionLag);
            metrics.setPartitionUtilization(partitionUtilization);
            
            metricsCache.put(topicConfig.getName(), metrics);
            return metrics;
        } catch (Exception e) {
            Log.errorf(e, "Failed to collect metrics for topic %s", topicConfig.getName());
            return metricsCache.getOrDefault(topicConfig.getName(), new TopicMetrics());
        }
    }
    
    private Map<Integer, Long> getConsumerLag(TopicConfig topicConfig) {
        Map<Integer, Long> lagMap = new HashMap<>();
        
        try {
            // Get consumer group description
            DescribeConsumerGroupsResult result = adminClient.describeConsumerGroups(
                Collections.singletonList(topicConfig.getConsumerGroup())
            );
            
            ConsumerGroupDescription description = result.all().get().get(topicConfig.getConsumerGroup());
            
            if (description != null && description.members() != null) {
                // For each partition, calculate lag
                // This is a simplified version - in production, you'd use the consumer API
                // to get exact lag per partition
                
                // Create a consumer to get partition assignments and lag
                Properties consumerProps = new Properties();
                consumerProps.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, 
                    configurationService.getAppConfig().getKafka().getBrokers());
                consumerProps.put(ConsumerConfig.GROUP_ID_CONFIG, topicConfig.getConsumerGroup());
                consumerProps.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, 
                    "org.apache.kafka.common.serialization.StringDeserializer");
                consumerProps.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, 
                    "org.apache.kafka.common.serialization.StringDeserializer");
                consumerProps.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, "false");
                
                try (KafkaConsumer<String, String> consumer = new KafkaConsumer<>(consumerProps)) {
                    // Get topic partitions
                    List<TopicPartition> partitions = consumer.partitionsFor(topicConfig.getName())
                        .stream()
                        .map(pi -> new TopicPartition(topicConfig.getName(), pi.partition()))
                        .collect(Collectors.toList());
                    
                    consumer.assign(partitions);
                    
                    // Get end offsets and committed offsets
                    Map<TopicPartition, Long> endOffsets = consumer.endOffsets(partitions);
                    Map<TopicPartition, Long> committedOffsets = new HashMap<>();
                    
                    // Get committed offsets for all partitions at once
                    try {
                        Map<TopicPartition, org.apache.kafka.clients.consumer.OffsetAndMetadata> committed = 
                            consumer.committed(new HashSet<>(partitions));
                        for (TopicPartition partition : partitions) {
                            org.apache.kafka.clients.consumer.OffsetAndMetadata offsetAndMetadata = 
                                committed.get(partition);
                            committedOffsets.put(partition, offsetAndMetadata != null ? offsetAndMetadata.offset() : 0L);
                        }
                    } catch (Exception e) {
                        // If committed() fails, set all to 0
                        for (TopicPartition partition : partitions) {
                            committedOffsets.put(partition, 0L);
                        }
                    }
                    
                    // Calculate lag
                    for (TopicPartition partition : partitions) {
                        long endOffset = endOffsets.getOrDefault(partition, 0L);
                        long committedOffset = committedOffsets.getOrDefault(partition, 0L);
                        long lag = Math.max(0, endOffset - committedOffset);
                        lagMap.put(partition.partition(), lag);
                    }
                }
            }
        } catch (InterruptedException | ExecutionException e) {
            Log.errorf(e, "Failed to get consumer lag for topic %s", topicConfig.getName());
        }
        
        return lagMap;
    }
    
    private Map<Integer, Double> calculateMessageRate(TopicConfig topicConfig) {
        Map<Integer, Double> rateMap = new HashMap<>();
        String key = topicConfig.getName();
        
        // Simplified message rate calculation
        // In production, you'd track actual message consumption over time
        long currentTime = System.currentTimeMillis();
        Long lastTime = lastMessageTime.get(key);
        Long lastCount = lastMessageCount.getOrDefault(key, 0L);
        
        // Get current offsets to estimate message count
        try {
            Properties consumerProps = new Properties();
            consumerProps.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, 
                configurationService.getAppConfig().getKafka().getBrokers());
            consumerProps.put(ConsumerConfig.GROUP_ID_CONFIG, topicConfig.getConsumerGroup());
            consumerProps.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, 
                "org.apache.kafka.common.serialization.StringDeserializer");
            consumerProps.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, 
                "org.apache.kafka.common.serialization.StringDeserializer");
            
            try (KafkaConsumer<String, String> consumer = new KafkaConsumer<>(consumerProps)) {
                List<TopicPartition> partitions = consumer.partitionsFor(topicConfig.getName())
                    .stream()
                    .map(pi -> new TopicPartition(topicConfig.getName(), pi.partition()))
                    .collect(Collectors.toList());
                
                consumer.assign(partitions);
                Map<TopicPartition, Long> endOffsets = consumer.endOffsets(partitions);
                
                long totalMessages = endOffsets.values().stream().mapToLong(Long::longValue).sum();
                
                if (lastTime != null && lastTime > 0) {
                    long timeDiff = currentTime - lastTime;
                    long messageDiff = totalMessages - lastCount;
                    double rate = timeDiff > 0 ? (messageDiff * 1000.0 / timeDiff) : 0.0;
                    
                    // Average rate across partitions
                    double avgRate = partitions.isEmpty() ? 0.0 : rate / partitions.size();
                    for (TopicPartition partition : partitions) {
                        rateMap.put(partition.partition(), avgRate);
                    }
                } else {
                    for (TopicPartition partition : partitions) {
                        rateMap.put(partition.partition(), 0.0);
                    }
                }
                
                lastMessageCount.put(key, totalMessages);
                lastMessageTime.put(key, currentTime);
            }
        } catch (Exception e) {
            Log.errorf(e, "Failed to calculate message rate for topic %s", topicConfig.getName());
        }
        
        return rateMap;
    }
    
    private Map<Integer, Double> calculatePartitionUtilization(TopicConfig topicConfig, Map<Integer, Long> partitionLag) {
        Map<Integer, Double> utilizationMap = new HashMap<>();
        
        // Simplified utilization based on lag
        // In production, you'd use actual partition size/capacity
        long maxLag = partitionLag.values().stream().mapToLong(Long::longValue).max().orElse(0L);
        double threshold = 10000.0; // Default threshold
        
        for (Map.Entry<Integer, Long> entry : partitionLag.entrySet()) {
            double utilization = maxLag > 0 ? (entry.getValue() * 100.0 / threshold) : 0.0;
            utilizationMap.put(entry.getKey(), Math.min(100.0, utilization));
        }
        
        return utilizationMap;
    }
    
    public void shutdown() {
        if (adminClient != null) {
            adminClient.close();
        }
    }
}

