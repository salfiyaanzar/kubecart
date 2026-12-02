variable "github_repository" {
  description = "Repository allowed to assume the roles, as owner/name."
  type        = string
}

variable "name_prefix" {
  description = "Prefix of the IAM role names."
  type        = string
}

variable "create_oidc_provider" {
  description = "Create the GitHub OIDC provider. Set to false when the account already has one."
  type        = bool
  default     = true
}

variable "ecr_repository_arns" {
  description = "Repositories the CI role may push to."
  type        = list(string)
}
