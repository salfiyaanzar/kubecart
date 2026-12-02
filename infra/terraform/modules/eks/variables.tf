variable "name" {
  description = "Cluster name, also used to name its IAM roles."
  type        = string
}

variable "kubernetes_version" {
  description = "Kubernetes minor version of the control plane and the node group."
  type        = string
}

variable "subnet_ids" {
  description = "Private subnets for the control plane network interfaces and the nodes."
  type        = list(string)
}

variable "endpoint_public_access_cidrs" {
  description = "CIDR ranges allowed to reach the public Kubernetes API endpoint, still subject to IAM."
  type        = list(string)
  default     = ["0.0.0.0/0"]
}

variable "instance_types" {
  description = "Instance types the managed node group may launch. Several similar types make Spot capacity easier to find."
  type        = list(string)
  default     = ["m6i.large"]
}

variable "capacity_type" {
  description = "ON_DEMAND, or SPOT for much cheaper nodes that AWS can reclaim at short notice."
  type        = string
  default     = "ON_DEMAND"

  validation {
    condition     = contains(["ON_DEMAND", "SPOT"], var.capacity_type)
    error_message = "capacity_type must be ON_DEMAND or SPOT."
  }
}

variable "disk_size_gb" {
  description = "Root volume size of each node in GiB."
  type        = number
  default     = 50
}

variable "min_size" {
  description = "Minimum number of nodes in the managed node group."
  type        = number
  default     = 2
}

variable "desired_size" {
  description = "Number of nodes the managed node group runs."
  type        = number
  default     = 2
}

variable "max_size" {
  description = "Maximum number of nodes in the managed node group."
  type        = number
  default     = 4
}

variable "admin_principal_arns" {
  description = "IAM users or roles granted cluster admin through EKS access entries, besides the cluster creator."
  type        = list(string)
  default     = []
}
