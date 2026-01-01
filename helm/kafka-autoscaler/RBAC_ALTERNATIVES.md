# RBAC Configuration Alternatives

If your cluster doesn't support `rbac.authorization.k8s.io/v1`, you have several options:

## Option 1: Use v1beta1 API Version (Recommended)

Update `helm/kafka-autoscaler/values.yaml`:

```yaml
rbac:
  create: true
  useClusterRole: true
  apiVersion: "rbac.authorization.k8s.io/v1beta1"
```

Then deploy:
```bash
helm install kafka-autoscaler ./helm/kafka-autoscaler
```

## Option 2: Use Role Instead of ClusterRole

If you only need to scale deployments in the same namespace:

```yaml
rbac:
  create: true
  useClusterRole: false  # Uses Role/RoleBinding instead
  apiVersion: "rbac.authorization.k8s.io/v1beta1"
```

**Note**: This limits scaling to deployments in the same namespace as the autoscaler.

## Option 3: Disable RBAC and Use Existing Permissions

If you want to use an existing ServiceAccount with permissions already granted:

```yaml
rbac:
  create: false  # Don't create RBAC resources

serviceAccount:
  create: false
  name: existing-service-account  # Use existing SA with permissions
```

Then manually ensure the ServiceAccount has the required permissions:
- `get`, `list`, `watch`, `update`, `patch` on `deployments` and `deployments/scale` in `apps` API group
- `get`, `list`, `watch` on `namespaces` in core API group

## Option 4: Manual RBAC Setup

1. Disable RBAC creation in Helm:
```yaml
rbac:
  create: false
```

2. Create RBAC resources manually using `kubectl` or `oc`:

```bash
# For OpenShift/Kubernetes with v1beta1
cat <<EOF | kubectl apply -f -
apiVersion: rbac.authorization.k8s.io/v1beta1
kind: ClusterRole
metadata:
  name: kafka-autoscaler
rules:
- apiGroups:
  - apps
  resources:
  - deployments
  - deployments/scale
  verbs:
  - get
  - list
  - watch
  - update
  - patch
- apiGroups:
  - ""
  resources:
  - namespaces
  verbs:
  - get
  - list
  - watch
---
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
  name: kafka-autoscaler
  namespace: kafka-autoscaler
EOF
```

## Checking Your Cluster's RBAC Support

To check which RBAC API versions your cluster supports:

```bash
kubectl api-versions | grep rbac
```

Common outputs:
- `rbac.authorization.k8s.io/v1` - Modern clusters (Kubernetes 1.8+)
- `rbac.authorization.k8s.io/v1beta1` - Older clusters (deprecated but still supported)
- Both - Most clusters support both

## OpenShift-Specific Notes

OpenShift typically supports RBAC, but you may need to:

1. Check if you have permissions to create ClusterRole/ClusterRoleBinding:
```bash
oc auth can-i create clusterrole
oc auth can-i create clusterrolebinding
```

2. If you don't have cluster-admin permissions, use Role/RoleBinding instead:
```yaml
rbac:
  create: true
  useClusterRole: false
  apiVersion: "rbac.authorization.k8s.io/v1beta1"
```

3. For OpenShift, you might also need to grant the ServiceAccount permissions via OpenShift's Security Context Constraints (SCC) if scaling requires special privileges.

