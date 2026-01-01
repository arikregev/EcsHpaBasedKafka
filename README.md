# Kafka-Based Autoscaling for OpenShift using KEDA

This repository contains Helm charts for automatically scaling OpenShift services based on Kafka topic metrics using KEDA (Kubernetes Event-Driven Autoscaling).

## Overview

The solution consists of two main components:

1. **KEDA Operator**: Installs the KEDA operator on your OpenShift cluster
2. **Kafka Scalers**: Configures ScaledObjects that monitor Kafka topics and scale your services automatically

### Architecture

```
┌─────────────────┐
│  Kafka Topics   │
└────────┬────────┘
         │
         ▼
┌─────────────────┐
│  KEDA Operator  │ ◄─── Monitors consumer lag
└────────┬────────┘
         │
         ▼
┌─────────────────┐
│  Kubernetes HPA │ ◄─── Created by KEDA
└────────┬────────┘
         │
         ▼
┌─────────────────┐
│ OpenShift       │
│ Deployments     │ ◄─── Scaled automatically
└─────────────────┘
```

## Prerequisites

- OpenShift cluster (or Kubernetes cluster)
- `kubectl` configured to access your cluster
- `helm` 3.x installed
- Kafka cluster accessible from your OpenShift cluster
- Existing OpenShift deployments that consume from Kafka topics
- Access to container images (if using private registry, ensure images are available):
  - `ghcr.io/kedacore/keda:2.12.0`
  - `ghcr.io/kedacore/keda-metrics-apiserver:2.12.0`

**Note**: This solution is self-contained and does not require internet access during installation. All Helm charts and manifests are included in this repository.

## Installation

### Step 1: Install KEDA Operator

This chart is self-contained and does not require internet access or external chart repositories.

**Important**: Depending on your Helm version, CRDs may need to be installed separately. See `helm/keda/INSTALL_CRDS.md` for details.

#### Quick Install (Helm 3.11+)

```bash
# Install KEDA operator (CRDs are included in the chart)
helm install keda ./helm/keda --namespace keda --create-namespace
```

#### Manual CRD Install (Older Helm versions or cluster policies)

```bash
# Install CRDs first
kubectl apply -f helm/keda/templates/crds.yaml

# Then install KEDA operator
helm install keda ./helm/keda --namespace keda --create-namespace
```

Verify installation:

```bash
kubectl get pods -n keda
```

You should see the KEDA operator and metrics API server pods running.

### Step 2: Configure Kafka Scalers

1. Edit `helm/kafka-scalers/values.yaml` to configure your services and topics:

```yaml
kafka:
  brokers: "your-kafka-broker:9092"
  defaultConsumerGroup: "default-consumer-group"
  defaultLagThreshold: 1000

services:
  - name: order-service
    deploymentName: order-service
    topics:
      - name: orders
        consumerGroup: order-service-group
        lagThreshold: 1000
      - name: order-events
        consumerGroup: order-service-group
        lagThreshold: 500
    minReplicas: 2
    maxReplicas: 10
    scalingBehavior: "or"
```

2. Install the Kafka scalers:

```bash
helm install kafka-scalers ./helm/kafka-scalers
```

### Step 3: Verify ScaledObjects

```bash
kubectl get scaledobjects
kubectl describe scaledobject <service-name>-scaledobject
```

## Configuration

### Kafka Configuration

```yaml
kafka:
  # Required: Kafka broker addresses
  brokers: "kafka-broker:9092"
  
  # Default consumer group (used if not specified per topic)
  defaultConsumerGroup: "default-consumer-group"
  
  # Default lag threshold per partition
  defaultLagThreshold: 1000
  
  # Optional: TLS configuration
  tls:
    enabled: true
    ca: "base64-encoded-ca-cert"
    cert: "base64-encoded-cert"
    key: "base64-encoded-key"
  
  # Optional: SASL authentication
  sasl:
    enabled: true
    mechanism: "plain"  # or "scram-sha256", "scram-sha512"
    username: "kafka-user"
    password: "kafka-password"
```

### Service Configuration

Each service can monitor multiple Kafka topics:

```yaml
services:
  - name: my-service
    # Target deployment name (must exist)
    deploymentName: my-service
    
    # Namespace (defaults to release namespace)
    namespace: "my-namespace"
    
    # Multiple topics configuration
    topics:
      - name: topic-1
        consumerGroup: my-service-group
        lagThreshold: 1000
      - name: topic-2
        consumerGroup: my-service-group
        lagThreshold: 500
    
    # Scaling configuration
    minReplicas: 2
    maxReplicas: 10
    
    # Scaling behavior with multiple topics
    # "or" = scale based on max lag (default)
    # "and" = scale only if all topics exceed threshold
    scalingBehavior: "or"
    
    # Cooldown periods (seconds)
    scaleUpCooldown: 60
    scaleDownCooldown: 300
    
    # Polling interval (seconds)
    pollingInterval: 30
```

### Scaling Behavior

When a service monitors multiple topics, you can configure how scaling decisions are made:

- **OR logic (default)**: Scales based on the maximum lag across all topics. If any topic has high lag, the service scales up.
- **AND logic**: Scales only when all topics exceed their thresholds. More conservative scaling.

## Examples

### Example 1: Single Topic Service

```yaml
services:
  - name: payment-service
    deploymentName: payment-service
    topics:
      - name: payments
    minReplicas: 1
    maxReplicas: 5
    lagThreshold: 500
```

### Example 2: Multiple Topics with OR Logic

```yaml
services:
  - name: order-service
    deploymentName: order-service
    topics:
      - name: orders
        consumerGroup: order-service-group
        lagThreshold: 1000
      - name: order-events
        consumerGroup: order-service-group
        lagThreshold: 500
    minReplicas: 2
    maxReplicas: 10
    scalingBehavior: "or"  # Scale if ANY topic has high lag
```

### Example 3: Multiple Topics with AND Logic

```yaml
services:
  - name: analytics-service
    deploymentName: analytics-service
    topics:
      - name: user-events
        lagThreshold: 2000
      - name: system-events
        lagThreshold: 1500
    minReplicas: 3
    maxReplicas: 20
    scalingBehavior: "and"  # Scale only if ALL topics have high lag
```

## Monitoring

### Check ScaledObject Status

```bash
kubectl get scaledobjects
kubectl describe scaledobject <service-name>-scaledobject
```

### Check HPA Status

KEDA automatically creates HPA resources:

```bash
kubectl get hpa
kubectl describe hpa <service-name>
```

### View Scaling Events

```bash
kubectl get events --sort-by='.lastTimestamp' | grep scaledobject
```

## Troubleshooting

### ScaledObject Not Scaling

1. Verify KEDA is running:
   ```bash
   kubectl get pods -n keda
   ```

2. Check ScaledObject status:
   ```bash
   kubectl describe scaledobject <service-name>-scaledobject
   ```

3. Verify Kafka connectivity:
   - Ensure Kafka brokers are accessible from OpenShift
   - Check consumer group exists and has active consumers
   - Verify topic names are correct

4. Check HPA status:
   ```bash
   kubectl describe hpa <service-name>
   ```

### Common Issues

**Issue**: ScaledObject shows "Unknown" status
- **Solution**: Check KEDA operator logs: `kubectl logs -n keda -l app=keda-operator`

**Issue**: Service not scaling despite high lag
- **Solution**: Verify `maxReplicas` is not already reached and deployment is not paused

**Issue**: Authentication errors
- **Solution**: Verify TLS/SASL configuration in `values.yaml` matches your Kafka setup

## Uninstallation

```bash
# Remove Kafka scalers
helm uninstall kafka-scalers

# Remove KEDA operator (optional - only if not used by other services)
helm uninstall keda
```

## Advanced Configuration

### Custom Metrics

KEDA supports custom metrics beyond consumer lag. Refer to the [KEDA documentation](https://keda.sh/docs/) for advanced configurations.

### Multiple Namespaces

To deploy scalers across multiple namespaces, use Helm's `--namespace` flag or configure `namespace` per service in `values.yaml`.

## References

- [KEDA Documentation](https://keda.sh/docs/)
- [KEDA Kafka Scaler](https://keda.sh/docs/scalers/apache-kafka/)
- [KEDA Helm Chart](https://github.com/kedacore/charts)

## License

[Add your license here]

