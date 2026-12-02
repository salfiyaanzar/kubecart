output "workload_identity_provider" {
  description = "Full provider resource name for google-github-actions/auth."
  value       = google_iam_workload_identity_pool_provider.github.name
}

output "ci_service_account_email" {
  description = "Service account that CI impersonates to push images."
  value       = google_service_account.ci.email
}

output "plan_service_account_email" {
  description = "Read-only service account that CI impersonates for terraform plan."
  value       = google_service_account.terraform_plan.email
}
