# Build and Deployment Guide

This guide explains how to build and deploy the Kafka Autoscaler service in an air-gapped environment.

## Prerequisites

- Java 21 JDK
- Maven 3.9+
- Docker (for building container image)
- Access to OpenShift/Kubernetes cluster
- Kafka cluster accessible from the cluster

## Building the Application

### 1. Build with Maven

```bash
# Clean and build the project
mvn clean package -DskipTests

# The built JAR will be in target/kafka-autoscaler-1.0.0-SNAPSHOT-runner.jar
```

### 2. Build Container Image

#### Option A: Using Docker

```bash
# Build the image
docker build -t kafka-autoscaler:1.0.0 .

# Tag for your registry (if needed)
docker tag kafka-autoscaler:1.0.0 your-registry/kafka-autoscaler:1.0.0

# Push to registry (if accessible)
docker push your-registry/kafka-autoscaler:1.0.0
```

#### Option B: Using Buildah (for OpenShift)

```bash
# Build the image
buildah bud -t kafka-autoscaler:1.0.0 .

# Tag for your registry
buildah tag kafka-autoscaler:1.0.0 your-registry/kafka-autoscaler:1.0.0

# Push to registry
buildah push your-registry/kafka-autoscaler:1.0.0
```

#### Option C: Using OpenShift Build

```bash
# Create build config
oc new-build --name=kafka-autoscaler \
  --dockerfile=Dockerfile \
  --binary=true

# Start build
oc start-build kafka-autoscaler --from-dir=. --follow
```

### 3. Customize Base Image (Air-Gapped)

If you're in an air-gapped environment, you may need to use a custom base image:

1. Replace the base image in `Dockerfile`:
   ```dockerfile
   FROM your-registry/ubi8/openjdk-21-runtime:latest
   ```

2. Or build a custom base image with Java 21 pre-installed.

## Configuration

### 1. Create Configuration File

Create an `application.properties` file with your service configurations:

```properties
# Kafka Configuration
kafka.brokers=kafka-broker:9092
kafka.consumerGroup=kafka-autoscaler

# Service 0: order-service
services.0.name=order-service
services.0.deploymentName=order-service
services.0.namespace=default
services.0.topics.0.name=orders
services.0.topics.0.consumerGroup=order-service-group
services.0.topics.1.name=order-events
services.0.topics.1.consumerGroup=order-service-group
services.0.scaling.minReplicas=2
services.0.scaling.maxReplicas=10
services.0.scaling.behavior=or
services.0.scaling.metrics.consumerLag.enabled=true
services.0.scaling.metrics.consumerLag.threshold=1000
services.0.scaling.metrics.consumerLag.weight=1.0
services.0.scaling.metrics.messageRate.enabled=true
services.0.scaling.metrics.messageRate.threshold=100
services.0.scaling.metrics.messageRate.weight=0.5
services.0.scaling.metrics.partitionUtilization.enabled=false
services.0.scaling.cooldown.scaleUp=60
services.0.scaling.cooldown.scaleDown=300
services.0.scaling.pollingInterval=30
```

### 2. Update Helm Values

Edit `helm/kafka-autoscaler/values.yaml` to match your environment:

- Update image repository and tag
- Configure Kafka brokers
- Update service configurations
- Adjust resource limits

## Deployment

### 1. Deploy with Helm

```bash
# Install the chart
helm install kafka-autoscaler ./helm/kafka-autoscaler \
  --namespace kafka-autoscaler \
  --create-namespace

# Or with custom values
helm install kafka-autoscaler ./helm/kafka-autoscaler \
  --namespace kafka-autoscaler \
  --create-namespace \
  -f custom-values.yaml
```

### 2. Deploy with kubectl/oc

```bash
# Apply manifests directly
kubectl apply -f helm/kafka-autoscaler/templates/

# Or use oc for OpenShift
oc apply -f helm/kafka-autoscaler/templates/
```

### 3. Verify Deployment

```bash
# Check pods
kubectl get pods -n kafka-autoscaler

# Check logs
kubectl logs -n kafka-autoscaler -l app.kubernetes.io/name=kafka-autoscaler

# Check service
kubectl get svc -n kafka-autoscaler

# Test health endpoint
kubectl port-forward -n kafka-autoscaler svc/kafka-autoscaler 8080:8080
curl http://localhost:8080/health
```

## Updating Configuration

### Option 1: Update ConfigMap

```bash
# Edit the ConfigMap
kubectl edit configmap -n kafka-autoscaler kafka-autoscaler-config

# Restart the pod to pick up changes
kubectl rollout restart deployment/kafka-autoscaler -n kafka-autoscaler
```

### Option 2: Update via Helm

```bash
# Update values.yaml and upgrade
helm upgrade kafka-autoscaler ./helm/kafka-autoscaler \
  --namespace kafka-autoscaler \
  -f updated-values.yaml
```

## Troubleshooting

### Build Issues

- **Maven dependencies**: Ensure all dependencies are available in your Maven repository (local or internal)
- **Base image**: Verify the base image is accessible in your registry
- **Java version**: Ensure Java 21 is available

### Runtime Issues

- **Kafka connection**: Check Kafka broker addresses and network connectivity
- **Kubernetes API**: Verify ServiceAccount has proper RBAC permissions
- **Configuration**: Check ConfigMap is mounted correctly
- **Logs**: Review pod logs for detailed error messages

### Scaling Issues

- **Permissions**: Verify ClusterRole and ClusterRoleBinding are correct
- **Deployment names**: Ensure deployment names match exactly
- **Namespaces**: Verify namespace permissions for cross-namespace scaling

## Uninstallation

```bash
# Remove with Helm
helm uninstall kafka-autoscaler --namespace kafka-autoscaler

# Or with kubectl
kubectl delete -f helm/kafka-autoscaler/templates/
```

