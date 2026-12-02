output "repository_id" {
  description = "Name of the Docker repository."
  value       = google_artifact_registry_repository.this.repository_id
}

output "repository_url" {
  description = "Registry path that image names are built from."
  value       = "${var.region}-docker.pkg.dev/${var.project_id}/${google_artifact_registry_repository.this.repository_id}"
}
