# KubeCart

[![user-service](https://github.com/salfiyaanzar/kubecart/actions/workflows/user-service.yml/badge.svg)](https://github.com/salfiyaanzar/kubecart/actions/workflows/user-service.yml)
[![product-service](https://github.com/salfiyaanzar/kubecart/actions/workflows/product-service.yml/badge.svg)](https://github.com/salfiyaanzar/kubecart/actions/workflows/product-service.yml)
[![order-service](https://github.com/salfiyaanzar/kubecart/actions/workflows/order-service.yml/badge.svg)](https://github.com/salfiyaanzar/kubecart/actions/workflows/order-service.yml)
[![api-gateway](https://github.com/salfiyaanzar/kubecart/actions/workflows/api-gateway.yml/badge.svg)](https://github.com/salfiyaanzar/kubecart/actions/workflows/api-gateway.yml)
[![infra](https://github.com/salfiyaanzar/kubecart/actions/workflows/infra.yml/badge.svg)](https://github.com/salfiyaanzar/kubecart/actions/workflows/infra.yml)
[![deploy-lint](https://github.com/salfiyaanzar/kubecart/actions/workflows/deploy-lint.yml/badge.svg)](https://github.com/salfiyaanzar/kubecart/actions/workflows/deploy-lint.yml)

KubeCart is a small e-commerce backend built to show a complete cloud delivery platform from commit to
production. Four Spring Boot microservices (users, products, orders and an API gateway) each have their
own GitHub Actions pipeline that runs the tests, enforces a SonarCloud quality gate, scans the container
image with Trivy and publishes it to Google Artifact Registry. Deployment is GitOps: the pipeline commits
the new image tag to this repository, and Argo CD rolls it out to a private GKE cluster with zero-downtime
rolling updates, autoscaling and rollback to any earlier release. The cluster, network, registry and
keyless CI access are provisioned with Terraform, and Prometheus and Grafana track latency, error rate and
pod restarts for every service.

**What it demonstrates**

- **Microservices**: four Spring Boot 4.2 services on Java 25, a database per service, Flyway migrations,
  declarative HTTP clients with timeouts and RFC 9457 error responses.
- **CI**: one reusable pipeline, path-filtered so only the changed service rebuilds:
  build and unit tests → SonarCloud quality gate → Docker build → Trivy scan → push → GitOps tag bump.
- **Security**: keyless GCP authentication through Workload Identity Federation, least-privilege service
  accounts and workflow permissions, non-root read-only containers, actions pinned to commit SHAs.
- **Infrastructure as code**: Terraform modules for a VPC with Cloud NAT, a private regional GKE cluster,
  Artifact Registry and the GitHub OIDC trust.
- **Continuous delivery**: Argo CD app-of-apps with automated sync, prune and self-heal, driving one shared
  Helm chart (rolling updates, HPA, PodDisruptionBudget, probes, ServiceMonitor).
- **Observability**: kube-prometheus-stack, a Grafana dashboard kept as code and PrometheusRule alerts.

## Architecture

```mermaid
flowchart LR
    dev([Developer]) -->|push / pull request| repo[GitHub repository]
    repo --> ci[GitHub Actions<br/>test, SonarCloud, Trivy]
    ci -->|push image:short-sha| gar[(Artifact Registry)]
    ci -->|commit image.tag| values[Helm values in Git]
    values -->|watched by| argo[Argo CD]
    argo -->|sync Helm releases| gke

    subgraph gke [GKE cluster]
        lb[LoadBalancer] --> gw[api-gateway]
        gw --> users[user-service]
        gw --> products[product-service]
        gw --> orders[order-service]
        orders --> users
        orders --> products
        users --> pg[(PostgreSQL)]
        products --> pg
        orders --> pg
        prom[Prometheus] -. scrapes .-> gw
        prom --> grafana[Grafana]
    end

    gar -->|image pull| gke
```

Prometheus scrapes every service through a ServiceMonitor; the diagram shows one edge to keep it readable.

## Tech stack

| Area | Tools |
| --- | --- |
| Services | Java 25, Spring Boot 4.2, Spring Cloud 2026.0 (Gateway on WebFlux), Spring Data JPA, Flyway, PostgreSQL 18 |
| Tests and quality | JUnit Jupiter 6 (the JUnit 5 programming model), Mockito, `@WebMvcTest` with MockMvc, JaCoCo, SonarCloud |
| Containers | Multi-stage Dockerfiles (Temurin JDK build, Temurin JRE Alpine runtime, non-root), Docker Compose |
| CI | GitHub Actions reusable workflow, Trivy, Workload Identity Federation, Dependabot |
| Infrastructure | Terraform 1.17, Google provider 8.12, GKE, VPC with Cloud NAT, Artifact Registry |
| Delivery | Helm 4, Argo CD 3.6 (app-of-apps) |
| Observability | Micrometer, Prometheus, Grafana, kube-prometheus-stack, Alertmanager |

## Repository layout

```
kubecart/
├── services/
│   ├── api-gateway/              Spring Cloud Gateway: routing, retries, request IDs
│   ├── user-service/             users: register, get, list
│   ├── product-service/          products: CRUD and stock reservations
│   └── order-service/            orders: checks the user and reserves stock over REST
├── deploy/
│   ├── helm/kubecart-service/    one chart shared by all four services
│   ├── helm/values/              per-service values; CI writes image.tag here
│   ├── argocd/                   root app (app-of-apps) and one Application per component
│   └── platform/                 in-cluster Postgres, kube-prometheus-stack values, dashboard, alerts
├── infra/terraform/
│   ├── modules/                  network, gke, artifact-registry, github-oidc
│   └── envs/dev/                 wires the modules together with a GCS state backend
├── monitoring/                   Prometheus and Grafana provisioning for Docker Compose
├── scripts/                      smoke test and manifest validation
├── .github/workflows/            per-service callers, the reusable pipeline, infra and deploy lint
├── docker-compose.yml
└── Makefile
```

Each service is an independent Maven project with its own wrapper, so it builds, tests and ships on its own.

## The services

All traffic enters through the gateway, which adds an `X-Request-Id` header and retries idempotent `GET`
requests on server errors. Errors use `application/problem+json`.

| Service | Endpoints |
| --- | --- |
| user-service | `POST /api/users`, `GET /api/users/{id}`, `GET /api/users` |
| product-service | `POST /api/products`, `GET /api/products/{id}`, `GET /api/products`, `PUT /api/products/{id}`, `DELETE /api/products/{id}`, `PUT /api/products/{id}/stock`, `POST /api/products/{id}/stock/reserve`, `POST /api/products/{id}/stock/release` |
| order-service | `POST /api/orders`, `GET /api/orders/{id}`, `GET /api/orders?userId=` |

Creating an order calls user-service to confirm the user exists, then reserves stock for each line in
product-service. A missing user returns `422`, insufficient stock returns `409`, and an unreachable
dependency returns `503`. If a later line fails, reservations already made are released. Stock is reserved
with a single conditional `UPDATE`, so concurrent orders cannot oversell.

Every service exposes `/actuator/health/liveness`, `/actuator/health/readiness` and `/actuator/prometheus`
on a separate management port (8081 in containers), which is never routed through the gateway.

## CI pipeline

Each service has a small caller workflow, such as [`user-service.yml`](.github/workflows/user-service.yml),
that runs on pushes and pull requests to `main` only when files under `services/user-service/` (or the
pipeline itself) change. It passes the service name to the reusable
[`_service-pipeline.yml`](.github/workflows/_service-pipeline.yml), so all four services build the same way.

| Stage | Job | What happens |
| --- | --- | --- |
| 1. Build and unit tests | `build` | `./mvnw verify` on Temurin 25 with a Maven cache: compiles, runs the unit tests and writes a JaCoCo report |
| 2. Quality gate | `quality-gate` | SonarCloud analysis of the classes and coverage from stage 1; the run fails if the quality gate fails |
| 3. Docker build | `image` | Multi-stage BuildKit build with layers cached in the GitHub Actions cache |
| 4. Trivy scan | `image` | Fails on CRITICAL or HIGH vulnerabilities that have a fix available |
| 5. Push | `image` | `main` only: authenticates to GCP through Workload Identity Federation and pushes `<region>-docker.pkg.dev/<project>/kubecart/<service>:<short-sha>` |
| 6. Release | `release` | Writes the new tag to `deploy/helm/values/<service>.yaml` and commits it as `github-actions[bot]`, rebasing and retrying when another service pushed at the same moment |

- Every job declares its own minimal permissions. Only `image` can request an OIDC token, only `release`
  can write to the repository, and on the GCP side only workflows running on `main` may impersonate the
  image-publishing service account.
- Concurrency groups cancel superseded pull request runs but never cancel a run on `main` that is already
  in progress, so two releases of the same service never overlap.
- The pipeline degrades gracefully before the cloud side exists. Without `SONAR_TOKEN` the quality gate is
  skipped, and without the GCP variables the image is still built and scanned but not pushed. The
  repository shows green checks from its first push.
- Actions are pinned to commit SHAs; Dependabot keeps them, the Maven dependencies, base images and the
  Terraform provider up to date.

Two more workflows guard the rest of the repository:

- [`infra.yml`](.github/workflows/infra.yml) runs `terraform fmt -check`, `init -backend=false` and
  `validate` on every change under `infra/`. On pull requests it also runs `terraform plan` with a
  dedicated read-only service account and writes the plan to the job summary.
- [`deploy-lint.yml`](.github/workflows/deploy-lint.yml) runs `helm lint --strict` and `helm template`
  for every values file, renders the kustomizations, and validates everything with kubeconform against
  Kubernetes 1.35 and the CRD schemas for ServiceMonitor, PrometheusRule and Argo CD Application. The chart
  ships a `values.schema.json`, so a typo in a values file fails the lint.

## GitOps and rollback

```
merge to main
  → CI pushes user-service:3f9c2ab to Artifact Registry
  → CI commits  image.tag: "3f9c2ab"  to deploy/helm/values/user-service.yaml
  → Argo CD sees the commit and upgrades the user-service Helm release
  → Kubernetes rolls the Deployment one pod at a time
```

The root Application in [`deploy/argocd/root-app.yaml`](deploy/argocd/root-app.yaml) points at
`deploy/argocd/apps/`, which holds one Application per service plus the platform apps (Postgres,
kube-prometheus-stack and the KubeCart dashboard and alerts). Sync-wave annotations apply the monitoring
stack first, then Postgres and the dashboards, then the services, and the service apps retry until the
ServiceMonitor CRD exists. Every app syncs automatically with `prune` and `selfHeal`, so manual `kubectl`
changes are reverted and removed manifests are deleted from the cluster.

**Zero-downtime updates.** Deployments use `RollingUpdate` with `maxSurge: 1` and `maxUnavailable: 0`: a
new pod must pass its readiness probe, which includes the database connection, before an old pod is
removed. A `preStop` sleep and Spring's graceful shutdown let in-flight requests finish, and a
PodDisruptionBudget keeps a pod running through node drains and GKE upgrades.

**Autoscaling.** Each service has a CPU-based HorizontalPodAutoscaler with limits from its values file. The
Deployment leaves `replicas` unset whenever the HPA is enabled, so Argo CD and the HPA never fight over it.

**Rollback.**

1. **Git (preferred).** `git revert <bump commit>` and push. Argo CD deploys the previous tag and Git stays
   the source of truth. Any earlier release works the same way: tags are immutable commit SHAs, and the
   registry cleanup policy only removes untagged images.
2. **Argo CD history (emergencies).** Automated sync would undo a manual rollback at once, and the root app
   would restore the child app's sync policy, so pause both first:

   ```bash
   argocd app set kubecart --sync-policy none
   argocd app set user-service --sync-policy none
   argocd app history user-service
   argocd app rollback user-service <history-id>
   ```

   Then revert the bump in Git and re-enable the root app with
   `argocd app set kubecart --sync-policy automated --auto-prune --self-heal`; it restores the child app's
   automated policy.

## Run it locally

Requirements: Docker with Compose v2, `make`, `curl` and `jq`. A JDK 25 is only needed to run the unit
tests outside Docker.

```bash
make up      # builds the four images and waits until every container is healthy
make smoke   # creates a user, a product and an order through the gateway and checks the error paths
make down    # stops everything and deletes the database volume
```

Compose runs one PostgreSQL container (its init script creates `userdb`, `productdb` and `orderdb`), the
four services, Prometheus and Grafana. Only the gateway is published on the host.

| URL | What |
| --- | --- |
| http://localhost:8080 | API gateway |
| http://localhost:9090 | Prometheus |
| http://localhost:3000 | Grafana, dashboard **KubeCart → KubeCart services** (anonymous read access, `admin`/`admin` to edit) |

Try the API through the gateway on a fresh stack:

```bash
curl -s -X POST localhost:8080/api/users -H 'Content-Type: application/json' \
  -d '{"email": "ada@example.com", "name": "Ada Lovelace"}'
# {"id":1,"email":"ada@example.com","name":"Ada Lovelace","createdAt":"2026-12-02T02:04:41.280171714Z"}

curl -s -X POST localhost:8080/api/products -H 'Content-Type: application/json' \
  -d '{"name": "Mechanical keyboard", "description": "Tactile switches", "price": 49.90, "stock": 5}'
# {"id":1,"name":"Mechanical keyboard","description":"Tactile switches","price":49.90,"stock":5,"createdAt":"2026-12-02T02:04:41.385970465Z"}

curl -s -X POST localhost:8080/api/orders -H 'Content-Type: application/json' \
  -d '{"userId": 1, "items": [{"productId": 1, "quantity": 2}]}'
# {"id":1,"userId":1,"items":[{"productId":1,"productName":"Mechanical keyboard","unitPrice":49.90,"quantity":2,"lineTotal":99.80}],"total":99.80,"createdAt":"2026-12-02T02:04:41.565608173Z"}

curl -s -X POST localhost:8080/api/orders -H 'Content-Type: application/json' \
  -d '{"userId": 1, "items": [{"productId": 1, "quantity": 10}]}'
# {"detail":"Not enough stock for product 1, 10 requested","status":409,"title":"Insufficient stock"}

curl -s -X POST localhost:8080/api/orders -H 'Content-Type: application/json' \
  -d '{"userId": 99, "items": [{"productId": 1, "quantity": 1}]}'
# {"detail":"User 99 does not exist","status":422,"title":"Unknown user"}
```

Other targets:

```bash
make test    # ./mvnw verify for every service (unit tests and JaCoCo reports)
make lint    # helm lint, kubeconform and terraform fmt/validate, as CI runs them
```

`make lint` needs `helm`, `kubeconform`, `kubectl` and `terraform` on the path.

## Deploy to GCP

You need `gcloud`, `terraform` (1.14 or newer), `kubectl`, `gh` and optionally the `argocd` CLI, plus a GCP
project with billing enabled. The repository must be public for Argo CD to read it without credentials.

**1. Create the Terraform state bucket**

```bash
export PROJECT_ID=<your-project-id>
export REGION=us-central1
export STATE_BUCKET="${PROJECT_ID}-tfstate"

gcloud auth login
gcloud auth application-default login
gcloud config set project "$PROJECT_ID"

gcloud storage buckets create "gs://${STATE_BUCKET}" --location="$REGION" --uniform-bucket-level-access
gcloud storage buckets update "gs://${STATE_BUCKET}" --versioning
```

**2. Provision the platform with Terraform**

```bash
cd infra/terraform/envs/dev
cp terraform.tfvars.example terraform.tfvars    # set project_id, state_bucket, zones and your IP range
terraform init -backend-config="bucket=${STATE_BUCKET}"
terraform plan -out=tfplan
terraform apply tfplan
```

This enables the required APIs and creates the VPC, subnet (with pod and service ranges), Cloud Router and
NAT, the private regional GKE cluster and its autoscaling node pool, the Artifact Registry repository, the
Workload Identity pool and provider restricted to `salfiyaanzar/kubecart`, and two service accounts: one
that may only push images, and a read-only one for `terraform plan` in CI.

**3. Configure GitHub**

Terraform outputs every repository variable the workflows read:

```bash
terraform output -json github_actions_variables \
  | jq -r 'to_entries[] | "\(.key) \(.value)"' \
  | while read -r name value; do gh variable set "$name" --body "$value" --repo salfiyaanzar/kubecart; done
```

For the quality gate, create a SonarCloud organization, import the repository, add one project per service
with the key `<organization>_kubecart-<service>`, and turn off Automatic Analysis. Then:

```bash
gh variable set SONAR_ORGANIZATION --body "<your-sonarcloud-organization>" --repo salfiyaanzar/kubecart
gh secret set SONAR_TOKEN --repo salfiyaanzar/kubecart
```

| Name | Type | Used by |
| --- | --- | --- |
| `GCP_PROJECT_ID`, `GCP_REGION`, `GAR_REPOSITORY` | variable | image name and registry |
| `WIF_PROVIDER`, `WIF_SERVICE_ACCOUNT` | variable | keyless login for pushing images |
| `TF_STATE_BUCKET`, `TF_PLAN_SERVICE_ACCOUNT` | variable | `terraform plan` on pull requests |
| `SONAR_ORGANIZATION` | variable | SonarCloud analysis |
| `SONAR_TOKEN` | secret | SonarCloud analysis |

If `main` is protected, allow `github-actions[bot]` to push the tag bump commits.

**4. Install Argo CD and bootstrap the cluster**

```bash
$(terraform output -raw get_credentials_command)

kubectl create namespace argocd
kubectl apply -n argocd --server-side --force-conflicts \
  -f https://raw.githubusercontent.com/argoproj/argo-cd/v3.6.3/manifests/install.yaml
kubectl -n argocd rollout status deployment/argocd-server

kubectl create namespace kubecart
kubectl -n kubecart create secret generic postgres-credentials \
  --from-literal=username=kubecart --from-literal=password="$(openssl rand -base64 24)"

kubectl create namespace monitoring
kubectl -n monitoring create secret generic grafana-admin \
  --from-literal=admin-user=admin --from-literal=admin-password="$(openssl rand -base64 24)"

kubectl apply -f deploy/argocd/root-app.yaml
```

Secrets are created out of band and only referenced by name in Git (`existingSecret`); no real values are
committed. The Argo CD UI is available through
`kubectl -n argocd port-forward svc/argocd-server 8443:443`, with the initial password in the
`argocd-initial-admin-secret` secret.

**5. Ship the first release**

The values files start with a placeholder tag, so the service pods wait for images until CI publishes them.
Push to `main` or start each pipeline by hand:

```bash
for service in user-service product-service order-service api-gateway; do
  gh workflow run "${service}.yml" --repo salfiyaanzar/kubecart
done
```

Each run pushes an image and commits its tag, and Argo CD rolls it out. Then run the smoke test against the
load balancer:

```bash
GATEWAY_IP=$(kubectl -n kubecart get service api-gateway -o jsonpath='{.status.loadBalancer.ingress[0].ip}')
GATEWAY_URL="http://${GATEWAY_IP}" ./scripts/smoke-test.sh
```

## Monitoring

kube-prometheus-stack runs in the `monitoring` namespace. Every service ships a ServiceMonitor that scrapes
`/actuator/prometheus`, and Micrometer publishes latency histograms tagged with the service name.

```bash
kubectl -n monitoring port-forward svc/kube-prometheus-stack-grafana 3000:80
kubectl -n monitoring port-forward svc/kube-prometheus-stack-prometheus 9090:9090
```

The **KubeCart services** dashboard is provisioned from
[`deploy/platform/monitoring/dashboards/kubecart-services.json`](deploy/platform/monitoring/dashboards/kubecart-services.json)
in both Grafana instances (the Grafana sidecar loads it in the cluster, Compose mounts it locally). It shows
request rate, p95 latency and 5xx error rate per service, container restarts and JVM heap usage. The
restarts panel relies on kube-state-metrics, so it stays empty under Compose.

Alerts live in [`prometheus-rules.yaml`](deploy/platform/monitoring/prometheus-rules.yaml):

| Alert | Fires when |
| --- | --- |
| `KubeCartHighErrorRate` | more than 5% of a service's requests return 5xx for 5 minutes |
| `KubeCartHighLatency` | a service's p95 latency stays above 1 second for 10 minutes |
| `KubeCartPodCrashLooping` | a container in `kubecart` has been in CrashLoopBackOff for 5 minutes |

The stack's default Kubernetes rules are kept, except the control plane ones, because GKE manages the
control plane.

## Cost notes

This is a demo environment, so the defaults lean towards low cost:

- The node pool uses Spot VMs and the example `tfvars` limits it to two zones with one node each, scaling
  up to three per zone under load.
- PostgreSQL runs as a single StatefulSet with a small persistent disk instead of a managed database.
- Google Managed Prometheus is switched off because kube-prometheus-stack already collects the metrics.
- Artifact Registry deletes untagged images after seven days, always keeping the 30 most recent versions.

The main ongoing costs are the GKE cluster management fee, the nodes, the load balancer for the gateway,
Cloud NAT and the persistent disks for Postgres and Prometheus. Check the GCP pricing calculator for current
prices, and tear the environment down when you are not using it.

## Teardown

Delete the Kubernetes resources first: the load balancer and persistent disks are created by Kubernetes,
not Terraform, and would outlive the cluster.

```bash
kubectl delete -f deploy/argocd/root-app.yaml    # Argo CD removes every app and its resources
kubectl -n kubecart delete pvc --all              # StatefulSet volumes are retained by default
kubectl -n monitoring delete pvc --all

cd infra/terraform/envs/dev
terraform destroy

gcloud storage rm --recursive "gs://${STATE_BUCKET}"
```

Workload Identity pools are soft-deleted for 30 days. To recreate the environment sooner, undelete the pool
or choose a different `pool_id`.

## Limitations and next steps

The in-cluster PostgreSQL is a single replica without backups and is only meant for the demo. The
production path is **Cloud SQL for PostgreSQL** with a private IP, automated backups and high availability,
reached from the pods through Workload Identity and IAM database authentication.

Other improvements, roughly in order:

- Store secrets in Secret Manager and sync them with External Secrets Operator instead of `kubectl create secret`.
- Put the gateway behind the Gateway API with a Google-managed TLS certificate and Cloud Armor.
- Add staging and production environments and promote releases between them through pull requests.
- Use Argo Rollouts for canary releases analysed against the same Prometheus metrics.
- Make stock reservations durable with an outbox or saga; today a reserve call that times out after
  product-service has committed leaves that stock reserved.
- Add Testcontainers integration tests and contract tests between order-service and its dependencies.
- Add OpenTelemetry tracing across the gateway and services, and route Alertmanager to Slack or PagerDuty.

## License

[MIT](LICENSE) © Salfiya Anzar
