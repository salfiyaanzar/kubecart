variable "project_id" {
  description = "GCP project that owns the repository."
  type        = string
}

variable "region" {
  description = "Region the repository is created in."
  type        = string
}

variable "repository_id" {
  description = "Name of the Docker repository."
  type        = string
}

variable "keep_recent_versions" {
  description = "Number of most recent image versions per package that cleanup never deletes."
  type        = number
  default     = 30
}

variable "reader_members" {
  description = "IAM members allowed to pull images, keyed by a static label."
  type        = map(string)
  default     = {}
}

variable "writer_members" {
  description = "IAM members allowed to push images, keyed by a static label."
  type        = map(string)
  default     = {}
}
