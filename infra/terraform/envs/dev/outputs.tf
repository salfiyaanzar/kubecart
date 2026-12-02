output "cluster_name" {
  description = "Name of the GKE cluster."
  value       = module.gke.cluster_name
}

output "get_credentials_command" {
  description = "Command that points kubectl at the cluster."
  value       = "gcloud container clusters get-credentials ${module.gke.cluster_name} --region ${var.region} --project ${var.project_id}"
}

output "artifact_registry_url" {
  description = "Registry path the CI pipeline pushes images to."
  value       = module.artifact_registry.repository_url
}

output "github_actions_variables" {
  description = "Repository variables read by the GitHub Actions workflows."
  value = {
    GCP_PROJECT_ID          = var.project_id
    GCP_REGION              = var.region
    GAR_REPOSITORY          = module.artifact_registry.repository_id
    WIF_PROVIDER            = module.github_oidc.workload_identity_provider
    WIF_SERVICE_ACCOUNT     = module.github_oidc.ci_service_account_email
    TF_PLAN_SERVICE_ACCOUNT = module.github_oidc.plan_service_account_email
    TF_STATE_BUCKET         = var.state_bucket
  }
}
