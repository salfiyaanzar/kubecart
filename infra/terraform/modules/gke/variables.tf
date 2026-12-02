variable "project_id" {
  description = "GCP project that owns the cluster."
  type        = string
}

variable "region" {
  description = "Region of the regional cluster."
  type        = string
}

variable "name" {
  description = "Cluster name, also used to name the node service account."
  type        = string
}

variable "network" {
  description = "ID of the VPC network the cluster joins."
  type        = string
}

variable "subnetwork" {
  description = "ID of the subnet used for nodes."
  type        = string
}

variable "pods_range_name" {
  description = "Secondary range of the subnet used for pod IPs."
  type        = string
}

variable "services_range_name" {
  description = "Secondary range of the subnet used for Service IPs."
  type        = string
}

variable "master_ipv4_cidr_block" {
  description = "Private /28 range for the control plane endpoint."
  type        = string
  default     = "172.16.0.0/28"
}

variable "master_authorized_networks" {
  description = "CIDR ranges allowed to reach the public control plane endpoint. Empty allows any address, still subject to IAM."
  type = list(object({
    cidr_block   = string
    display_name = string
  }))
  default = []
}

variable "release_channel" {
  description = "GKE release channel that drives control plane and node upgrades."
  type        = string
  default     = "REGULAR"
}

variable "node_zones" {
  description = "Zones for the nodes. Empty uses every zone in the region."
  type        = list(string)
  default     = []
}

variable "machine_type" {
  description = "Machine type of the primary node pool."
  type        = string
  default     = "e2-standard-2"
}

variable "disk_size_gb" {
  description = "Boot disk size of each node in GB."
  type        = number
  default     = 50
}

variable "min_nodes_per_zone" {
  description = "Lower bound for the node pool autoscaler, per zone."
  type        = number
  default     = 1
}

variable "max_nodes_per_zone" {
  description = "Upper bound for the node pool autoscaler, per zone."
  type        = number
  default     = 3
}

variable "spot" {
  description = "Use Spot VMs for the node pool. Much cheaper, but nodes can be reclaimed at any time."
  type        = bool
  default     = false
}

variable "deletion_protection" {
  description = "Block terraform destroy from deleting the cluster."
  type        = bool
  default     = true
}
