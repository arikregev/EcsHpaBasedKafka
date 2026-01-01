# KEDA Operator Helm Chart

This Helm chart installs the KEDA (Kubernetes Event-Driven Autoscaling) operator on your OpenShift cluster.

## Overview

KEDA is a Kubernetes-based Event Driven Autoscaler. With KEDA, you can drive the scaling of any container in Kubernetes based on the number of events needing to be processed.

This chart is self-contained and does not require internet access or external chart dependencies.

## Prerequisites

- Kubernetes/OpenShift cluster
- `kubectl` configured to access your cluster
- `helm` 3.x installed
- Access to container images:
  - `ghcr.io/kedacore/keda:2.12.0`
  - `ghcr.io/kedacore/keda-metrics-apiserver:2.12.0`

## Installation

### Step 1: Install CRDs (if not already installed)

The Custom Resource Definitions (CRDs) are included in this chart. However, if your cluster requires CRDs to be installed separately, you can apply them manually:

```bash
kubectl apply -f helm/keda/templates/crds.yaml
```

### Step 2: Install KEDA

```bash
helm install keda ./helm/keda
```

Or install to a specific namespace:

```bash
helm install keda ./helm/keda --namespace keda --create-namespace
```

## Configuration

Key configuration options are available in `values.yaml`:

- **Operator image**: Customize the KEDA operator image and tag
- **Metrics server**: Enable/disable and configure the metrics API server
- **Resources**: Set CPU and memory limits/requests
- **Replicas**: Configure replica counts for high availability
- **Security**: Configure security contexts and service accounts

## Verification

After installation, verify that KEDA is running:

```bash
kubectl get pods -n keda
```

You should see the KEDA operator and metrics API server pods running.

Check the operator logs:

```bash
kubectl logs -n keda -l app=keda-operator
```

## Uninstallation

```bash
helm uninstall keda
```

Note: CRDs are not automatically removed. To remove CRDs manually:

```bash
kubectl delete crd scaledobjects.keda.sh scaledjobs.keda.sh triggerauthentications.keda.sh clustertriggerauthentications.keda.sh
```

