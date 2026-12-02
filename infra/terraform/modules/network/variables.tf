variable "project_id" {
  description = "GCP project that owns the network."
  type        = string
}

variable "region" {
  description = "Region for the subnet, Cloud Router and Cloud NAT."
  type        = string
}

variable "name" {
  description = "Prefix used in the name of every network resource."
  type        = string
}

variable "subnet_cidr" {
  description = "Primary range of the subnet, used for GKE node IPs."
  type        = string
  default     = "10.10.0.0/20"
}

variable "pods_cidr" {
  description = "Secondary range for GKE pod IPs."
  type        = string
  default     = "10.20.0.0/14"
}

variable "services_cidr" {
  description = "Secondary range for GKE Service IPs."
  type        = string
  default     = "10.24.0.0/20"
}
