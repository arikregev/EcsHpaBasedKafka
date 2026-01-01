# Kafka Scalers Helm Chart

This Helm chart creates KEDA ScaledObjects for autoscaling OpenShift services based on Kafka topic metrics.

## Overview

This chart generates ScaledObject CRDs that instruct KEDA to monitor Kafka topics and automatically scale your OpenShift deployments based on consumer lag.

## Installation

```bash
helm install kafka-scalers ./helm/kafka-scalers
```

## Configuration

See the main [README.md](../../README.md) for detailed configuration examples.

Key configuration areas:

- **Kafka connection**: Brokers, authentication, TLS
- **Service mappings**: Which services monitor which topics
- **Scaling parameters**: Min/max replicas, thresholds, cooldowns
- **Multiple topics**: Support for services consuming from multiple topics

## Values

| Parameter | Description | Default |
|-----------|-------------|---------|
| `kafka.brokers` | Kafka broker addresses | `"kafka-broker:9092"` |
| `kafka.defaultConsumerGroup` | Default consumer group | `"default-consumer-group"` |
| `kafka.defaultLagThreshold` | Default lag threshold | `1000` |
| `services` | List of service configurations | `[]` |

## Examples

See the main [README.md](../../README.md) for configuration examples.

