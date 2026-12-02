#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")/.."

chart=deploy/helm/kubecart-service
kubernetes_version="${KUBERNETES_VERSION:-1.35.0}"
crd_schemas='https://raw.githubusercontent.com/datreeio/CRDs-catalog/main/{{.Group}}/{{.ResourceKind}}_{{.ResourceAPIVersion}}.json'
kubeconform_args=(
  -strict
  -summary
  -kubernetes-version "$kubernetes_version"
  -schema-location default
  -schema-location "$crd_schemas"
)

for values in deploy/helm/values/*.yaml; do
  release=$(basename "$values" .yaml)
  echo "==> helm: $release"
  helm lint "$chart" --strict --quiet --values "$values"
  helm template "$release" "$chart" --namespace kubecart --values "$values" | kubeconform "${kubeconform_args[@]}"
done

for kustomization in deploy/platform/*/kustomization.yaml; do
  dir=$(dirname "$kustomization")
  echo "==> kustomize: $dir"
  kubectl kustomize "$dir" | kubeconform "${kubeconform_args[@]}"
done

echo "==> argocd"
kubeconform "${kubeconform_args[@]}" deploy/argocd
