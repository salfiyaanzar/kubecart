output "registry" {
  description = "Registry host that image names start with."
  value       = "${data.aws_caller_identity.current.account_id}.dkr.ecr.${data.aws_region.current.region}.amazonaws.com"
}

output "namespace" {
  description = "Prefix of every repository name."
  value       = var.namespace
}

output "repository_urls" {
  description = "Repository URL of each service."
  value       = { for service, repository in aws_ecr_repository.this : service => repository.repository_url }
}

output "repository_arns" {
  description = "ARNs of all repositories, for scoping push permissions."
  value       = [for repository in aws_ecr_repository.this : repository.arn]
}
