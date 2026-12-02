variable "region" {
  description = "AWS region for every resource."
  type        = string
  default     = "us-east-1"
}

variable "github_repository" {
  description = "GitHub repository allowed to assume the CI roles."
  type        = string
  default     = "salfiyaanzar/kubecart"
}

variable "create_github_oidc_provider" {
  description = "Create the GitHub OIDC provider. Set to false when the account already has one."
  type        = bool
  default     = true
}

variable "state_bucket" {
  description = "S3 bucket that stores this Terraform state, created before the first init."
  type        = string
}

variable "az_count" {
  description = "Number of availability zones for the subnets and nodes."
  type        = number
  default     = 2
}

variable "kubernetes_version" {
  description = "Kubernetes version of the EKS cluster."
  type        = string
  default     = "1.37"
}

variable "endpoint_public_access_cidrs" {
  description = "CIDR ranges allowed to reach the Kubernetes API endpoint."
  type        = list(string)
  default     = ["0.0.0.0/0"]
}

variable "capacity_type" {
  description = "Node capacity type, SPOT to cut cost or ON_DEMAND for stable nodes."
  type        = string
  default     = "SPOT"
}

variable "instance_types" {
  description = "Instance types for the node group, all with the same CPU and memory."
  type        = list(string)
  default     = ["m6i.large", "m6a.large", "m5.large", "m5a.large"]
}

variable "min_size" {
  description = "Minimum number of nodes."
  type        = number
  default     = 2
}

variable "desired_size" {
  description = "Number of nodes to run."
  type        = number
  default     = 3
}

variable "max_size" {
  description = "Maximum number of nodes."
  type        = number
  default     = 5
}

variable "admin_principal_arns" {
  description = "Extra IAM users or roles that get cluster admin access."
  type        = list(string)
  default     = []
}
