# ServiceAccount Configuration Alternatives

If your infrastructure blocks ServiceAccount creation, you have several options:

## Option 1: Use Default Service Account (Recommended if SA creation is blocked)

Update `helm/kafka-autoscaler/values.yaml`:

```yaml
serviceAccount:
  create: false
  name: ""  # Empty = use default service account

rbac:
  create: true  # Still create RBAC, but bind to default SA
  useClusterRole: true
  apiVersion: "rbac.authorization.k8s.io/v1beta1"  # Use v1beta1 if v1 not supported
```

The RBAC will bind to the `default` service account in the deployment namespace.

**Important**: You must ensure the default service account has the necessary permissions. The RBAC resources will grant these permissions automatically.

## Option 2: Use Existing Service Account

If you have an existing ServiceAccount with the required permissions:

```yaml
serviceAccount:
  create: false
  name: existing-service-account  # Name of existing SA

rbac:
  create: false  # Don't create RBAC if SA already has permissions
```

Or if you want to grant permissions via RBAC:

```yaml
serviceAccount:
  create: false
  name: existing-service-account

rbac:
  create: true  # Create RBAC to grant permissions to existing SA
  useClusterRole: true
  apiVersion: "rbac.authorization.k8s.io/v1beta1"
```

## Option 3: Disable Both ServiceAccount and RBAC

If you want to handle permissions entirely outside of Helm:

```yaml
serviceAccount:
  create: false
  name: ""  # Use default SA

rbac:
  create: false  # Don't create RBAC
```

Then manually grant permissions to the default service account or the pod's service account using your infrastructure's tools.

## Required Permissions

Regardless of which ServiceAccount is used, it needs these permissions:

### For ClusterRole (cross-namespace scaling):
- `get`, `list`, `watch`, `update`, `patch` on `deployments` and `deployments/scale` in `apps` API group
- `get`, `list`, `watch` on `namespaces` in core API group

### For Role (same-namespace only):
- `get`, `list`, `watch`, `update`, `patch` on `deployments` and `deployments/scale` in `apps` API group
- `get`, `list`, `watch` on `namespaces` in core API group (if needed)

## Manual Permission Granting

If you can't create RBAC resources either, you can grant permissions manually:

### Using kubectl/oc:

```bash
# Create ClusterRole
cat <<EOF | kubectl apply -f -
apiVersion: rbac.authorization.k8s.io/v1beta1
kind: ClusterRole
metadata:
  name: kafka-autoscaler
rules:
- apiGroups: ["apps"]
  resources: ["deployments", "deployments/scale"]
  verbs: ["get", "list", "watch", "update", "patch"]
- apiGroups: [""]
  resources: ["namespaces"]
  verbs: ["get", "list", "watch"]
EOF

# Bind to default service account
cat <<EOF | kubectl apply -f -
apiVersion: rbac.authorization.k8s.io/v1beta1
kind: ClusterRoleBinding
metadata:
  name: kafka-autoscaler
roleRef:
  apiGroup: rbac.authorization.k8s.io
  kind: ClusterRole
  name: kafka-autoscaler
subjects:
- kind: ServiceAccount
  name: default
  namespace: kafka-autoscaler  # Your deployment namespace
EOF
```

## OpenShift-Specific

For OpenShift, you might also need to:

1. Grant the service account access via OpenShift's Security Context Constraints (SCC)
2. Use OpenShift's role-based access control if RBAC is not available

## Verification

After deployment, verify the pod is using the correct service account:

```bash
kubectl get pod -n kafka-autoscaler -o jsonpath='{.items[0].spec.serviceAccountName}'
```

Check if permissions are working:

```bash
kubectl auth can-i update deployments --namespace=default --as=system:serviceaccount:kafka-autoscaler:default
```

Replace `default` with your target namespace and adjust the service account name if using a different one.

