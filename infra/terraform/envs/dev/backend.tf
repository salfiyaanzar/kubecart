terraform {
  # Bucket names are global, so the bucket is passed at init time: -backend-config="bucket=<name>".
  backend "gcs" {
    prefix = "kubecart/dev"
  }
}
