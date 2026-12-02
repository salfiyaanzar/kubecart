variable "name" {
  description = "Prefix used in the name of every network resource."
  type        = string
}

variable "cluster_name" {
  description = "EKS cluster that places load balancers in these subnets."
  type        = string
}

variable "cidr_block" {
  description = "CIDR range of the VPC."
  type        = string
  default     = "10.0.0.0/16"
}

variable "az_count" {
  description = "Number of availability zones to spread the subnets across."
  type        = number
  default     = 2

  validation {
    condition     = var.az_count >= 2 && var.az_count <= 4
    error_message = "EKS needs subnets in at least two availability zones; this layout supports up to four."
  }
}
