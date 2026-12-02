provider "google" {
  project = var.project_id
  region  = var.region

  default_labels = {
    app         = "kubecart"
    environment = "dev"
    managed-by  = "terraform"
  }
}

locals {
  name = "kubecart-dev"

  required_apis = [
    "artifactregistry.googleapis.com",
    "compute.googleapis.com",
    "container.googleapis.com",
    "iam.googleapis.com",
    "iamcredentials.googleapis.com",
    "sts.googleapis.com",
  ]
}

resource "google_project_service" "this" {
  for_each = toset(local.required_apis)

  service            = each.value
  disable_on_destroy = false
}

module "network" {
  source = "../../modules/network"

  project_id = var.project_id
  region     = var.region
  name       = local.name

  depends_on = [google_project_service.this]
}

module "gke" {
  source = "../../modules/gke"

  project_id                 = var.project_id
  region                     = var.region
  name                       = local.name
  network                    = module.network.network_id
  subnetwork                 = module.network.subnet_id
  pods_range_name            = module.network.pods_range_name
  services_range_name        = module.network.services_range_name
  master_authorized_networks = var.master_authorized_networks
  node_zones                 = var.node_zones
  machine_type               = var.machine_type
  min_nodes_per_zone         = var.min_nodes_per_zone
  max_nodes_per_zone         = var.max_nodes_per_zone
  spot                       = var.spot_nodes
  deletion_protection        = false

  depends_on = [google_project_service.this]
}

module "github_oidc" {
  source = "../../modules/github-oidc"

  project_id        = var.project_id
  github_repository = var.github_repository
  state_bucket      = var.state_bucket

  depends_on = [google_project_service.this]
}

module "artifact_registry" {
  source = "../../modules/artifact-registry"

  project_id    = var.project_id
  region        = var.region
  repository_id = "kubecart"

  reader_members = {
    gke_nodes = "serviceAccount:${module.gke.node_service_account_email}"
  }

  writer_members = {
    github_ci = "serviceAccount:${module.github_oidc.ci_service_account_email}"
  }

  depends_on = [google_project_service.this]
}
