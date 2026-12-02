output "network_id" {
  description = "ID of the VPC network."
  value       = google_compute_network.this.id
}

output "network_name" {
  description = "Name of the VPC network."
  value       = google_compute_network.this.name
}

output "subnet_id" {
  description = "ID of the GKE subnet."
  value       = google_compute_subnetwork.this.id
}

output "pods_range_name" {
  description = "Name of the secondary range for pod IPs."
  value       = local.pods_range_name
}

output "services_range_name" {
  description = "Name of the secondary range for Service IPs."
  value       = local.services_range_name
}
