SERVICES := user-service product-service order-service api-gateway

.DEFAULT_GOAL := help

.PHONY: help up down logs ps smoke test lint

help: ## Show available targets
	@grep -E '^[a-z-]+:.*## ' $(MAKEFILE_LIST) | awk 'BEGIN {FS = ":.*## "} {printf "  %-12s %s\n", $$1, $$2}'

up: ## Build the images and start the full stack
	docker compose up --build --detach --wait

down: ## Stop the stack and delete its volumes
	docker compose down --volumes

logs: ## Follow logs from every container
	docker compose logs --follow

ps: ## Show container status
	docker compose ps

smoke: ## Create a user, a product and an order through the gateway
	./scripts/smoke-test.sh

test: ## Run unit tests and coverage for every service
	@for service in $(SERVICES); do \
		echo "==> $$service"; \
		(cd services/$$service && ./mvnw -B -q verify) || exit 1; \
	done

lint: ## Validate Helm charts, Kubernetes manifests and Terraform
	./scripts/validate-manifests.sh
	terraform -chdir=infra/terraform fmt -check -recursive
	terraform -chdir=infra/terraform/envs/dev init -backend=false -input=false > /dev/null
	terraform -chdir=infra/terraform/envs/dev validate
