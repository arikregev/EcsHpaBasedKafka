# Installing KEDA CRDs

The KEDA Custom Resource Definitions (CRDs) are included in this chart. However, depending on your Helm version and cluster configuration, CRDs may need to be installed separately.

## Option 1: Install via Helm (Helm 3.11+)

If your Helm version supports CRD installation from templates, the CRDs will be installed automatically when you run:

```bash
helm install keda ./helm/keda
```

## Option 2: Install CRDs Manually (Recommended for older Helm versions)

If your Helm version doesn't support CRD installation from templates, or if your cluster policy requires CRDs to be installed separately, install them first:

```bash
kubectl apply -f helm/keda/templates/crds.yaml
```

Then install the KEDA operator:

```bash
helm install keda ./helm/keda
```

## Option 3: Install CRDs with Helm Hook (Alternative)

You can also extract and apply the CRDs manually:

```bash
# Extract CRDs from the chart
helm template keda ./helm/keda | grep -A 1000 "kind: CustomResourceDefinition" > crds.yaml

# Apply CRDs
kubectl apply -f crds.yaml

# Install KEDA
helm install keda ./helm/keda
```

## Verifying CRD Installation

After installation, verify the CRDs are installed:

```bash
kubectl get crd | grep keda.sh
```

You should see:
- `scaledobjects.keda.sh`
- `scaledjobs.keda.sh`
- `triggerauthentications.keda.sh`
- `clustertriggerauthentications.keda.sh`

