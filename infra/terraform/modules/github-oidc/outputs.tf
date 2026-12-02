output "ci_role_arn" {
  description = "Role that CI assumes on main to push images."
  value       = aws_iam_role.ci.arn
}

output "terraform_plan_role_arn" {
  description = "Read-only role that CI assumes to run terraform plan."
  value       = aws_iam_role.terraform_plan.arn
}

output "oidc_provider_arn" {
  description = "ARN of the GitHub OIDC provider the roles trust."
  value       = local.oidc_provider_arn
}
