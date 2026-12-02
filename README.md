# KubeCart

[![user-service](https://github.com/salfiyaanzar/kubecart/actions/workflows/user-service.yml/badge.svg)](https://github.com/salfiyaanzar/kubecart/actions/workflows/user-service.yml)
[![product-service](https://github.com/salfiyaanzar/kubecart/actions/workflows/product-service.yml/badge.svg)](https://github.com/salfiyaanzar/kubecart/actions/workflows/product-service.yml)
[![order-service](https://github.com/salfiyaanzar/kubecart/actions/workflows/order-service.yml/badge.svg)](https://github.com/salfiyaanzar/kubecart/actions/workflows/order-service.yml)
[![api-gateway](https://github.com/salfiyaanzar/kubecart/actions/workflows/api-gateway.yml/badge.svg)](https://github.com/salfiyaanzar/kubecart/actions/workflows/api-gateway.yml)
[![infra](https://github.com/salfiyaanzar/kubecart/actions/workflows/infra.yml/badge.svg)](https://github.com/salfiyaanzar/kubecart/actions/workflows/infra.yml)
[![deploy-lint](https://github.com/salfiyaanzar/kubecart/actions/workflows/deploy-lint.yml/badge.svg)](https://github.com/salfiyaanzar/kubecart/actions/workflows/deploy-lint.yml)

KubeCart is a small e-commerce backend that I built to work through the whole path from a `git push` to a service running on Kubernetes in AWS.

The app itself is kept simple: three Spring Boot services for users, products and orders, with a gateway in front. Most of the work is in everything around them:

- Each service has its own GitHub Actions pipeline. It runs the tests, checks a SonarCloud quality gate, builds a Docker image, scans it with Trivy and pushes it to Amazon ECR.
- CI never deploys anything itself. It commits the new image tag to this repo, and Argo CD rolls it out to an EKS cluster.
- Terraform sets up the VPC, the EKS cluster, the ECR repositories and the IAM role that CI uses. CI signs in to AWS through GitHub OIDC, so there are no access keys stored anywhere.
- Prometheus and Grafana track request rate, latency, errors and restarts for each service, and the alerts live in the repo.
- The whole thing also runs locally with Docker Compose.

## Architecture

```mermaid
flowchart LR
    dev([Developer]) -->|push / pull request| repo[GitHub repository]
    repo --> ci[GitHub Actions<br/>test, SonarCloud, Trivy]
    ci -->|OIDC role, push image:short-sha| ecr[(Amazon ECR)]
    ci -->|commit image.tag| values[Helm values in Git]
    values -->|watched by| argo[Argo CD]
    argo -->|sync Helm releases| eks

    subgraph eks [Amazon EKS cluster]
        nlb[Network Load Balancer] --> gw[api-gateway]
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

    ecr -->|image pull| eks
```

Prometheus scrapes all four services. Only one of those arrows is drawn, to keep the diagram readable.

## Stack

- **Services:** Java 25, Spring Boot 4.2, Spring Cloud Gateway, Spring Data JPA, Flyway, PostgreSQL 18
- **Testing:** JUnit, Mockito, MockMvc, JaCoCo, SonarCloud
- **Containers:** multi-stage Dockerfiles, Docker Compose, Trivy
- **CI:** GitHub Actions, Dependabot
- **Infrastructure:** Terraform, AWS (VPC, EKS, ECR, IAM)
- **Deployment:** Helm, Argo CD
- **Monitoring:** Prometheus, Grafana, Alertmanager

## Repo layout

```
kubecart/
├── services/
│   ├── api-gateway/              routing, retries, request IDs
│   ├── user-service/
│   ├── product-service/
│   └── order-service/
├── deploy/
│   ├── helm/kubecart-service/    one Helm chart shared by all four services
│   ├── helm/values/              values per service (CI updates image.tag here)
│   ├── argocd/                   root app and one Application per component
│   └── platform/                 Postgres, kube-prometheus-stack, dashboard, alerts
├── infra/terraform/
│   ├── modules/                  vpc, eks, ecr, github-oidc
│   └── envs/dev/
├── monitoring/                   Prometheus and Grafana config for Docker Compose
├── scripts/                      smoke test, manifest validation
├── .github/workflows/
├── docker-compose.yml
└── Makefile
```

Each service is its own Maven project with its own wrapper, so it can be built, tested and released on its own.

## Services

Everything goes through the gateway. It adds an `X-Request-Id` header to each request and retries `GET` requests that fail with a server error. Errors come back as `application/problem+json`.

```
user-service      POST   /api/users
                  GET    /api/users/{id}
                  GET    /api/users

product-service   POST   /api/products
                  GET    /api/products/{id}
                  GET    /api/products
                  PUT    /api/products/{id}
                  DELETE /api/products/{id}
                  PUT    /api/products/{id}/stock
                  POST   /api/products/{id}/stock/reserve
                  POST   /api/products/{id}/stock/release

order-service     POST   /api/orders
                  GET    /api/orders/{id}
                  GET    /api/orders?userId=
```

Placing an order first checks with user-service that the user exists, then reserves stock for each item in product-service. If one item fails, any stock already reserved for that order is released again. Stock is reserved with a single conditional `UPDATE`, so two orders can't both take the last item.

- unknown user or product: `422`
- not enough stock: `409`
- user-service or product-service unreachable: `503`

Health checks and metrics (`/actuator/health/liveness`, `/actuator/health/readiness`, `/actuator/prometheus`) are on a separate management port, 8081 in the containers, and the gateway doesn't route to it.

## Running it locally

You need Docker with Compose v2, `make`, `curl` and `jq`. JDK 25 is only needed if you want to run the tests outside Docker.

```bash
make up      # build the images and start everything, waits until all containers are healthy
make smoke   # create a user, a product and an order through the gateway, and check the error cases
make down    # stop everything and delete the database volume
```

This starts one Postgres container (with a database per service), the four services, Prometheus and Grafana. Three things are exposed on your machine:

- API gateway: http://localhost:8080
- Prometheus: http://localhost:9090
- Grafana: http://localhost:3000. The dashboard is under KubeCart → KubeCart services. You can view it without logging in; log in as `admin` / `admin` to edit.

Some requests to try on a fresh stack:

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

`make test` runs the unit tests for every service. `make lint` runs the same Helm, kubeconform and Terraform checks as CI. It needs `helm`, `kubeconform`, `kubectl` and `terraform` installed.

## CI/CD

Each service has a short workflow file, like [`user-service.yml`](.github/workflows/user-service.yml), that only runs when something in that service's folder changes. All four call the same shared pipeline, [`_service-pipeline.yml`](.github/workflows/_service-pipeline.yml):

1. `./mvnw verify`: compile, run the unit tests, write the coverage report
2. SonarCloud analysis. The job fails if the quality gate fails.
3. Docker build, with layers cached between runs
4. Trivy scan. Fails if a CRITICAL or HIGH vulnerability has a fix available.
5. On `main` only: sign in to AWS with OIDC and push `kubecart/<service>:<short-sha>` to ECR
6. Commit the new image to `deploy/helm/values/<service>.yaml` as `github-actions[bot]`

A few details:

- The IAM role CI uses only accepts tokens from workflows running on `main` in this repo, and it can only push to the four KubeCart repositories.
- Each job only gets the permissions it needs. Only the image job can request an AWS token, and only the release job can write to the repo.
- If two services release at the same time, the release job rebases and tries again. Runs on `main` are never cancelled halfway, so two releases of the same service can't overlap.
- Without `SONAR_TOKEN` or the AWS variables, those steps are skipped instead of failing, so the pipeline still builds and scans everything before any cloud setup is done.
- Actions are pinned to commit SHAs. Dependabot keeps them up to date, along with the Maven dependencies, base images and the Terraform provider.

There are two more workflows. [`infra.yml`](.github/workflows/infra.yml) runs `terraform fmt` and `validate` on any change under `infra/`, and on pull requests it also runs `terraform plan` with a read-only role and writes the plan to the job summary. [`deploy-lint.yml`](.github/workflows/deploy-lint.yml) lints and renders the Helm chart for every service, then checks the output, the kustomizations and the Argo CD apps with kubeconform against Kubernetes 1.37.

## Deployment and rollback

Argo CD uses the app-of-apps pattern. The root app, [`deploy/argocd/root-app.yaml`](deploy/argocd/root-app.yaml), points at `deploy/argocd/apps/`, which has one Application per service plus Postgres, kube-prometheus-stack and the dashboard and alerts. Sync waves bring up monitoring first, then Postgres, then the services. Every app syncs automatically with prune and self-heal, so anything changed by hand with `kubectl` gets reverted.

A release looks like this:

```
merge to main
  → CI pushes kubecart/user-service:3f9c2ab to ECR
  → CI commits  image.tag: "3f9c2ab"  to deploy/helm/values/user-service.yaml
  → Argo CD picks up the commit and upgrades the user-service release
  → Kubernetes replaces the pods one at a time
```

Rollouts add one new pod at a time and only remove an old one after the new one passes its readiness check, which includes the database connection. A `preStop` sleep and graceful shutdown let in-flight requests finish, and a PodDisruptionBudget keeps at least one pod running while nodes are drained. Each service also has a CPU-based HorizontalPodAutoscaler. The Deployment leaves `replicas` out when the HPA is on, so Argo CD and the HPA don't fight over it.

To roll back, revert the tag bump commit and push. Argo CD deploys the previous image. Tags are commit SHAs and ECR tags can't be overwritten, so any older release can be brought back the same way.

In an emergency you can roll back from Argo CD's history instead. Auto-sync would undo that straight away, so turn it off on the root app and the service app first:

```bash
argocd app set kubecart --sync-policy none
argocd app set user-service --sync-policy none
argocd app history user-service
argocd app rollback user-service <history-id>
```

Afterwards, revert the commit in Git and turn auto-sync back on with `argocd app set kubecart --sync-policy automated --auto-prune --self-heal`. That restores it on the service app too.

## Deploying to AWS

You need the AWS CLI v2 signed in with permission to create IAM roles, Terraform 1.14 or newer, `kubectl`, `gh`, `jq`, and optionally the `argocd` CLI. The repo has to be public so Argo CD can read it without credentials. Run everything from the repo root.

### 1. Create the Terraform state bucket

```bash
export AWS_REGION=us-east-1
export STATE_BUCKET="kubecart-dev-tfstate-$(aws sts get-caller-identity --query Account --output text)"

aws s3api create-bucket --bucket "$STATE_BUCKET" --region "$AWS_REGION"
aws s3api put-bucket-versioning --bucket "$STATE_BUCKET" --versioning-configuration Status=Enabled
```

Outside `us-east-1`, add `--create-bucket-configuration LocationConstraint="$AWS_REGION"` to `create-bucket`. State locking uses a lock file in S3, so you don't need a DynamoDB table.

### 2. Run Terraform

```bash
cp infra/terraform/envs/dev/terraform.tfvars.example infra/terraform/envs/dev/terraform.tfvars
# edit terraform.tfvars: set state_bucket, region and the CIDR allowed to reach the Kubernetes API

terraform -chdir=infra/terraform/envs/dev init \
  -backend-config="bucket=${STATE_BUCKET}" -backend-config="region=${AWS_REGION}"
terraform -chdir=infra/terraform/envs/dev plan -out=dev.tfplan
terraform -chdir=infra/terraform/envs/dev apply dev.tfplan
```

This creates:

- a VPC across two availability zones with public and private subnets, one NAT gateway and an S3 endpoint
- an EKS 1.37 cluster with a managed node group of Spot instances, plus the managed add-ons (VPC CNI, kube-proxy, CoreDNS, Pod Identity agent, and the EBS CSI driver with a default StorageClass)
- four ECR repositories with immutable tags and scan on push
- the GitHub OIDC provider and two IAM roles: `kubecart-ci`, which pushes images from `main`, and `kubecart-tf-plan`, a read-only role for plans in CI

If your AWS account already has a GitHub OIDC provider, set `create_github_oidc_provider = false` and Terraform will use the existing one.

### 3. Set up GitHub

Terraform outputs the variables the workflows need:

```bash
terraform -chdir=infra/terraform/envs/dev output -json github_actions_variables \
  | jq -r 'to_entries[] | "\(.key) \(.value)"' \
  | while read -r name value; do gh variable set "$name" --body "$value" --repo salfiyaanzar/kubecart; done

gh variable set TF_DEV_TFVARS --repo salfiyaanzar/kubecart < infra/terraform/envs/dev/terraform.tfvars
```

These are repository variables, not secrets, so don't put anything sensitive in `terraform.tfvars`.

For SonarCloud, create an organization, import the repo, add one project per service with the key `<organization>_kubecart-<service>`, and turn off Automatic Analysis. Then:

```bash
gh variable set SONAR_ORGANIZATION --body "<your-sonarcloud-organization>" --repo salfiyaanzar/kubecart
gh secret set SONAR_TOKEN --repo salfiyaanzar/kubecart
```

| Name | Type | Used for |
| --- | --- | --- |
| `AWS_REGION`, `AWS_ROLE_ARN`, `ECR_REPOSITORY_PREFIX` | variable | pushing images to ECR |
| `TF_STATE_BUCKET`, `TF_PLAN_ROLE_ARN`, `TF_DEV_TFVARS` | variable | `terraform plan` on pull requests |
| `SONAR_ORGANIZATION` | variable | SonarCloud |
| `SONAR_TOKEN` | secret | SonarCloud |

If `main` is protected, allow `github-actions[bot]` to push to it, because the release step commits there.

### 4. Install Argo CD

```bash
$(terraform -chdir=infra/terraform/envs/dev output -raw update_kubeconfig_command)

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

The secrets are created by hand and only referenced by name in the chart, so nothing secret is committed. To open the Argo CD UI, run `kubectl -n argocd port-forward svc/argocd-server 8443:443`. The initial admin password is in the `argocd-initial-admin-secret` secret.

### 5. Ship the first release

The values files start with a placeholder registry and tag, so the pods can't start until CI has pushed real images. Run the four pipelines:

```bash
for service in user-service product-service order-service api-gateway; do
  gh workflow run "${service}.yml" --repo salfiyaanzar/kubecart
done
```

Each run pushes an image and commits the new image and tag, and Argo CD deploys it. When the load balancer's DNS name resolves, run the smoke test against it:

```bash
GATEWAY_HOST=$(kubectl -n kubecart get service api-gateway -o jsonpath='{.status.loadBalancer.ingress[0].hostname}')
GATEWAY_URL="http://${GATEWAY_HOST}" ./scripts/smoke-test.sh
```

## Monitoring

kube-prometheus-stack runs in the `monitoring` namespace and finds each service through its ServiceMonitor.

```bash
kubectl -n monitoring port-forward svc/kube-prometheus-stack-grafana 3000:80
kubectl -n monitoring port-forward svc/kube-prometheus-stack-prometheus 9090:9090
```

The KubeCart services dashboard ([`kubecart-services.json`](deploy/platform/monitoring/dashboards/kubecart-services.json)) shows request rate, p95 latency, 5xx rate, container restarts and JVM heap for each service. The same file is loaded by Grafana in the cluster and in Docker Compose. The restarts panel needs kube-state-metrics, so it stays empty locally.

The alerts are in [`prometheus-rules.yaml`](deploy/platform/monitoring/prometheus-rules.yaml):

- `KubeCartHighErrorRate`: more than 5% of a service's requests return 5xx for 5 minutes
- `KubeCartHighLatency`: p95 latency above 1 second for 10 minutes
- `KubeCartPodCrashLooping`: a container in `kubecart` has been crash-looping for 5 minutes

The default Kubernetes alerts from the chart are kept, apart from the control plane ones that EKS doesn't expose.

## Cost

The environment is meant to be created and destroyed as needed, so I've kept the defaults cheap. The nodes are Spot instances, and one NAT gateway serves both availability zones. Image pulls go through a free S3 endpoint instead of the NAT gateway. Postgres runs in the cluster instead of RDS, and ECR deletes untagged images after 7 days. The cluster is on the standard support policy, so it gets upgraded instead of moving to paid extended support.

You still pay for the EKS control plane, the EC2 nodes, the NAT gateway, the load balancer and the EBS volumes, so destroy it when you're done.

## Teardown

Delete the Kubernetes resources before running `terraform destroy`. Kubernetes created the load balancer and the EBS volumes, not Terraform, so they would be left behind, and the load balancer's network interfaces would stop the subnets from being deleted.

```bash
kubectl delete -f deploy/argocd/root-app.yaml    # Argo CD removes every app and its resources
kubectl -n kubecart delete pvc --all              # StatefulSet volumes are kept by default
kubectl -n monitoring delete pvc --all
kubectl -n kubecart get service api-gateway       # wait until this returns NotFound

terraform -chdir=infra/terraform/envs/dev destroy
```

Then empty the state bucket, including old versions, and delete it.

## Limitations and next steps

Some things I know are missing:

- Postgres is a single pod with no backups. For real use I'd move to RDS for PostgreSQL with Multi-AZ and automated backups, and give the pods database access through EKS Pod Identity.
- The node group has a fixed size, so the HPAs can only scale pods within it. Karpenter or Cluster Autoscaler would let the nodes scale too.
- Creating an order isn't idempotent. If a client retries after a gateway timeout, it can create a second order. And if a reserve call times out after product-service has already saved it, that stock stays reserved. An idempotency key plus an outbox or saga would fix both.

What I'd add next:

- secrets in AWS Secrets Manager, synced with External Secrets Operator
- the AWS Load Balancer Controller, with an ALB, an ACM certificate and WAF in front of the gateway
- one NAT gateway per availability zone
- separate staging and production environments, with releases promoted through pull requests
- canary releases with Argo Rollouts
- Testcontainers and contract tests
- OpenTelemetry tracing, and Alertmanager notifications to Slack

## License

[MIT](LICENSE) © Salfiya Anzar
