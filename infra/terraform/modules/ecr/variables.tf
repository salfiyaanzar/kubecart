variable "namespace" {
  description = "Prefix of every repository name, as in <namespace>/<service>."
  type        = string
}

variable "repositories" {
  description = "Services that get a repository."
  type        = list(string)
}

variable "untagged_expiry_days" {
  description = "Days after which untagged images are deleted."
  type        = number
  default     = 7
}

variable "force_delete" {
  description = "Allow terraform destroy to delete repositories that still contain images."
  type        = bool
  default     = false
}
