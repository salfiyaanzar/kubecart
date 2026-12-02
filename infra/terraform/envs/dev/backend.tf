terraform {
  # Bucket names are global, so bucket and region are passed at init time with -backend-config.
  backend "s3" {
    key          = "kubecart/dev/terraform.tfstate"
    encrypt      = true
    use_lockfile = true
  }
}
