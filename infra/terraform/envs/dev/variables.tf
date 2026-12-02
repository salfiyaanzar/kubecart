variable "project_id" {
  description = "GCP project to deploy into."
  type        = string
}

variable "region" {
  description = "Region for the cluster, network and Artifact Registry."
  type        = string
  default     = "us-central1"
}

variable "github_repository" {
  description = "GitHub repository allowed to authenticate through Workload Identity Federation."
  type        = string
  default     = "salfiyaanzar/kubecart"
}

variable "state_bucket" {
  description = "GCS bucket that stores this Terraform state, created before the first init."
  type        = string
}

variable "node_zones" {
  description = "Zones for the GKE nodes. Empty spreads them across every zone in the region."
  type        = list(string)
  default     = []
}

variable "machine_type" {
  description = "Machine type of the GKE node pool."
  type        = string
  default     = "e2-standard-2"
}

variable "min_nodes_per_zone" {
  description = "Minimum number of nodes per zone."
  type        = number
  default     = 1
}

variable "max_nodes_per_zone" {
  description = "Maximum number of nodes per zone."
  type        = number
  default     = 3
}

variable "spot_nodes" {
  description = "Run the node pool on Spot VMs to cut cost. Nodes can be reclaimed at short notice."
  type        = bool
  default     = true
}

variable "master_authorized_networks" {
  description = "CIDR ranges allowed to reach the GKE control plane. Empty allows any address, still subject to IAM."
  type = list(object({
    cidr_block   = string
    display_name = string
  }))
  default = []
}
