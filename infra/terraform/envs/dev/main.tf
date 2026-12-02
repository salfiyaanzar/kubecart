provider "aws" {
  region = var.region

  default_tags {
    tags = {
      Application = "kubecart"
      Environment = "dev"
      ManagedBy   = "terraform"
    }
  }
}

locals {
  name     = "kubecart-dev"
  services = ["user-service", "product-service", "order-service", "api-gateway"]
}

module "vpc" {
  source = "../../modules/vpc"

  name         = local.name
  cluster_name = local.name
  az_count     = var.az_count
}

module "eks" {
  source = "../../modules/eks"

  name                         = local.name
  kubernetes_version           = var.kubernetes_version
  subnet_ids                   = module.vpc.private_subnet_ids
  endpoint_public_access_cidrs = var.endpoint_public_access_cidrs
  capacity_type                = var.capacity_type
  instance_types               = var.instance_types
  min_size                     = var.min_size
  desired_size                 = var.desired_size
  max_size                     = var.max_size
  admin_principal_arns         = var.admin_principal_arns
}

module "ecr" {
  source = "../../modules/ecr"

  namespace    = "kubecart"
  repositories = local.services

  # Dev only: lets terraform destroy remove repositories that still hold images.
  force_delete = true
}

module "github_oidc" {
  source = "../../modules/github-oidc"

  name_prefix          = "kubecart"
  github_repository    = var.github_repository
  create_oidc_provider = var.create_github_oidc_provider
  ecr_repository_arns  = module.ecr.repository_arns
}
