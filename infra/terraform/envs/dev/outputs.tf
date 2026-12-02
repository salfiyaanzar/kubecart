output "cluster_name" {
  description = "Name of the EKS cluster."
  value       = module.eks.cluster_name
}

output "update_kubeconfig_command" {
  description = "Command that points kubectl at the cluster."
  value       = "aws eks update-kubeconfig --name ${module.eks.cluster_name} --region ${var.region}"
}

output "ecr_repository_urls" {
  description = "ECR repository of each service."
  value       = module.ecr.repository_urls
}

output "github_actions_variables" {
  description = "Repository variables read by the GitHub Actions workflows."
  value = {
    AWS_REGION            = var.region
    AWS_ROLE_ARN          = module.github_oidc.ci_role_arn
    ECR_REPOSITORY_PREFIX = module.ecr.namespace
    TF_PLAN_ROLE_ARN      = module.github_oidc.terraform_plan_role_arn
    TF_STATE_BUCKET       = var.state_bucket
  }
}
