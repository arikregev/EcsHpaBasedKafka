# Kafka-Based Autoscaling for OpenShift

A custom Quarkus-based service that monitors Kafka topics and automatically scales OpenShift deployments based on configurable metrics (consumer lag, message rate, partition utilization).

## Overview

This solution provides a self-contained Quarkus application that:
- Monitors multiple Kafka topics per service
- Collects configurable metrics (consumer lag, message rate, partition utilization)
- Automatically scales OpenShift deployments via Kubernetes API
- Supports OR/AND scaling logic for multiple topics
- Works in air-gapped environments with no external dependencies

### Architecture

```
┌─────────────────┐
│  Kafka Topics   │
└────────┬────────┘
         │
         ▼
┌─────────────────────────┐
│  Quarkus Autoscaler     │ ◄─── Monitors metrics
│  Service                 │      Calculates scaling
└────────┬────────────────┘
         │
         ▼
┌─────────────────┐
│  Kubernetes API │ ◄─── Scales deployments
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
- `kubectl` or `oc` configured to access your cluster
- `helm` 3.x installed (optional, for deployment)
- Java 21 JDK and Maven 3.9+ (for building)
- Docker or Buildah (for building container image)
- Kafka cluster accessible from your OpenShift cluster
- Existing OpenShift deployments that consume from Kafka topics

**Note**: This solution is fully self-contained and works in air-gapped environments. No internet access is required at runtime.

## Quick Start

### 1. Build the Application

```bash
# Build with Maven
mvn clean package -DskipTests

# Build container image
docker build -t kafka-autoscaler:1.0.0 .
```

See [BUILD.md](BUILD.md) for detailed build instructions.

### 2. Configure Services

Edit `helm/kafka-autoscaler/values.yaml` to configure your services. The Helm chart will automatically convert the YAML values to `application.properties` format in the ConfigMap:

```yaml
config:
  kafka:
    brokers: "kafka:9092"
    consumerGroup: "kafka-autoscaler"
  
  services:
    - name: order-service
      deploymentName: order-service
      namespace: default
      topics:
        - name: orders
          consumerGroup: order-service-group
        - name: order-events
          consumerGroup: order-service-group
      scaling:
        minReplicas: 2
        maxReplicas: 10
        behavior: "or"
        metrics:
          consumerLag:
            enabled: true
            threshold: 1000
            weight: 1.0
          messageRate:
            enabled: true
            threshold: 100
            weight: 0.5
        cooldown:
          scaleUp: 60
          scaleDown: 300
```

Alternatively, you can provide a direct `application.properties` file that will be mounted as a ConfigMap.

### 3. Deploy

```bash
# Deploy with Helm
helm install kafka-autoscaler ./helm/kafka-autoscaler \
  --namespace kafka-autoscaler \
  --create-namespace
```

## Configuration

### Service Configuration

Each service can monitor multiple Kafka topics:

```yaml
services:
  - name: my-service
    deploymentName: my-service
    namespace: default
    topics:
      - name: topic-1
        consumerGroup: my-service-group
      - name: topic-2
        consumerGroup: my-service-group
    scaling:
      minReplicas: 2
      maxReplicas: 10
      behavior: "or"  # or "and"
      metrics:
        consumerLag:
          enabled: true
          threshold: 1000
          weight: 1.0
        messageRate:
          enabled: true
          threshold: 100
          weight: 0.5
        partitionUtilization:
          enabled: false
      cooldown:
        scaleUp: 60    # seconds
        scaleDown: 300 # seconds
      pollingInterval: 30  # seconds
```

### Metrics Configuration

The autoscaler supports three configurable metrics:

1. **Consumer Lag**: Number of messages behind per partition
   - Threshold: Maximum lag before scaling
   - Weight: Influence on scaling decision

2. **Message Rate**: Messages per second per partition
   - Threshold: Maximum rate before scaling
   - Weight: Influence on scaling decision

3. **Partition Utilization**: Percentage of partition capacity used
   - Threshold: Maximum utilization before scaling
   - Weight: Influence on scaling decision

### Scaling Behavior

When a service monitors multiple topics:

- **OR logic (default)**: Scales based on the maximum metric value across all topics. If any topic has high load, the service scales up.
- **AND logic**: Scales only when all topics exceed their thresholds. More conservative scaling.

### Scaling Formula

```
scaleFactor = max(
  (consumerLag / lagThreshold) * lagWeight,
  (messageRate / rateThreshold) * rateWeight,
  (partitionUtilization / utilThreshold) * utilWeight
)
targetReplicas = min(maxReplicas, max(minReplicas, currentReplicas * scaleFactor))
```

## Examples

### Example 1: Single Topic Service

```properties
services.0.name=payment-service
services.0.deploymentName=payment-service
services.0.topics.0.name=payments
services.0.topics.0.consumerGroup=payment-service-group
services.0.scaling.minReplicas=1
services.0.scaling.maxReplicas=5
services.0.scaling.metrics.consumerLag.enabled=true
services.0.scaling.metrics.consumerLag.threshold=500
```

### Example 2: Multiple Topics with OR Logic

```properties
services.0.name=order-service
services.0.deploymentName=order-service
services.0.topics.0.name=orders
services.0.topics.0.consumerGroup=order-service-group
services.0.topics.1.name=order-events
services.0.topics.1.consumerGroup=order-service-group
services.0.scaling.minReplicas=2
services.0.scaling.maxReplicas=10
services.0.scaling.behavior=or
services.0.scaling.metrics.consumerLag.enabled=true
services.0.scaling.metrics.consumerLag.threshold=1000
```

### Example 3: Multiple Topics with AND Logic

```properties
services.0.name=analytics-service
services.0.deploymentName=analytics-service
services.0.topics.0.name=user-events
services.0.topics.0.consumerGroup=analytics-group
services.0.topics.1.name=system-events
services.0.topics.1.consumerGroup=analytics-group
services.0.scaling.minReplicas=3
services.0.scaling.maxReplicas=20
services.0.scaling.behavior=and
services.0.scaling.metrics.consumerLag.enabled=true
services.0.scaling.metrics.consumerLag.threshold=2000
```

## Monitoring

### Check Service Status

```bash
# Check pods
kubectl get pods -n kafka-autoscaler

# Check logs
kubectl logs -n kafka-autoscaler -l app.kubernetes.io/name=kafka-autoscaler -f

# Check service
kubectl get svc -n kafka-autoscaler
```

### Health Endpoints

```bash
# Liveness probe
curl http://kafka-autoscaler:8080/health/live

# Readiness probe
curl http://kafka-autoscaler:8080/health/ready

# General health
curl http://kafka-autoscaler:8080/health
```

### View Scaling Events

```bash
# Check deployment scaling
kubectl get deployments -A --watch

# View autoscaler logs for scaling decisions
kubectl logs -n kafka-autoscaler -l app.kubernetes.io/name=kafka-autoscaler | grep -i scale
```

## Troubleshooting

### Service Not Scaling

1. **Check Configuration**:
   ```bash
   kubectl get configmap -n kafka-autoscaler kafka-autoscaler-config -o yaml
   ```

2. **Verify Kafka Connectivity**:
   - Check Kafka broker addresses
   - Verify network connectivity from pod to Kafka
   - Check consumer group exists

3. **Check Kubernetes Permissions**:
   ```bash
   kubectl get clusterrole kafka-autoscaler
   kubectl get clusterrolebinding kafka-autoscaler
   ```

4. **Review Logs**:
   ```bash
   kubectl logs -n kafka-autoscaler -l app.kubernetes.io/name=kafka-autoscaler
   ```

### Common Issues

**Issue**: Service shows "Unknown" status
- **Solution**: Check pod logs for Kafka connection errors

**Issue**: Service not scaling despite high lag
- **Solution**: 
  - Verify `maxReplicas` is not already reached
  - Check cooldown period hasn't expired
  - Verify deployment name matches exactly

**Issue**: Authentication errors
- **Solution**: Verify ServiceAccount has proper RBAC permissions

**Issue**: Configuration not loading
- **Solution**: 
  - Check ConfigMap is mounted correctly
  - Verify properties syntax in ConfigMap (check for `application.properties` key)
  - Check `APP_CONFIG_PATH` environment variable points to `/etc/kafka-autoscaler/application.properties`

## Updating Configuration

### Option 1: Update ConfigMap

```bash
# Edit the ConfigMap
kubectl edit configmap -n kafka-autoscaler kafka-autoscaler-config

# Restart the pod
kubectl rollout restart deployment/kafka-autoscaler -n kafka-autoscaler
```

### Option 2: Update via Helm

```bash
# Update values.yaml and upgrade
helm upgrade kafka-autoscaler ./helm/kafka-autoscaler \
  --namespace kafka-autoscaler \
  -f updated-values.yaml
```

## Uninstallation

```bash
# Remove with Helm
helm uninstall kafka-autoscaler --namespace kafka-autoscaler

# Or with kubectl
kubectl delete -f helm/kafka-autoscaler/templates/
```

## Development

### Running Locally

```bash
# Run with Maven
mvn quarkus:dev

# Or run the built JAR
java -jar target/kafka-autoscaler-1.0.0-SNAPSHOT-runner.jar
```

### Building

See [BUILD.md](BUILD.md) for detailed build and deployment instructions.

## Technology Stack

- **Java 21**: Runtime
- **Quarkus 3.30+**: Framework
- **Maven 3.9+**: Build tool
- **Kafka Client**: For monitoring topics
- **Kubernetes Client (Fabric8)**: For scaling deployments
- **SmallRye Health**: For health checks

## License

[Add your license here]
