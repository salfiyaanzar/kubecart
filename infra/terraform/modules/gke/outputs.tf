output "cluster_name" {
  description = "Name of the GKE cluster."
  value       = google_container_cluster.this.name
}

output "cluster_location" {
  description = "Region the cluster runs in."
  value       = google_container_cluster.this.location
}

output "cluster_endpoint" {
  description = "Public endpoint of the control plane."
  value       = google_container_cluster.this.endpoint
  sensitive   = true
}

output "node_service_account_email" {
  description = "Service account used by the nodes, for granting image pull access."
  value       = google_service_account.nodes.email
}

output "workload_pool" {
  description = "Workload Identity pool for binding Kubernetes service accounts to Google service accounts."
  value       = google_container_cluster.this.workload_identity_config[0].workload_pool
}
