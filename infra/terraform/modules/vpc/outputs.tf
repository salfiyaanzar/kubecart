output "vpc_id" {
  description = "ID of the VPC."
  value       = aws_vpc.this.id
}

output "public_subnet_ids" {
  description = "Public subnets, used for internet-facing load balancers and the NAT gateway."
  value       = [for subnet in aws_subnet.public : subnet.id]
}

output "private_subnet_ids" {
  description = "Private subnets, used for the EKS control plane interfaces, nodes and pods."
  value       = [for subnet in aws_subnet.private : subnet.id]
}
