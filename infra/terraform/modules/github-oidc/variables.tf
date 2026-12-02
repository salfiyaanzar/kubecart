variable "project_id" {
  description = "GCP project that owns the identity pool and service accounts."
  type        = string
}

variable "github_repository" {
  description = "Repository allowed to authenticate, as owner/name."
  type        = string
}

variable "pool_id" {
  description = "ID of the Workload Identity pool."
  type        = string
  default     = "github-actions"
}

variable "provider_id" {
  description = "ID of the OIDC provider inside the pool."
  type        = string
  default     = "github"
}

variable "ci_service_account_id" {
  description = "Account ID of the service account that pushes images."
  type        = string
  default     = "kubecart-ci"
}

variable "plan_service_account_id" {
  description = "Account ID of the read-only service account used for terraform plan."
  type        = string
  default     = "kubecart-tf-plan"
}

variable "state_bucket" {
  description = "GCS bucket holding Terraform state, readable by the plan service account."
  type        = string
}
