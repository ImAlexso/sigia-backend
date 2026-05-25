# Backend CI/CD Pipeline — SIGIA

This document describes the CI/CD pipeline used to build, test, package, containerize, and deploy the SIGIA backend application to Microsoft Azure.

The pipeline is designed to be **multi-environment**, **safe by default**, and **production-ready**, ensuring that code is validated before it reaches any environment and that deployments are controlled through Azure DevOps.

---

## Overview

The backend pipeline automates the delivery lifecycle of the backend application:

1. Build and test the backend
2. Generate a reusable JAR artifact
3. Validate the Docker image build
4. Provide feedback in Pull Requests
5. Build and push a versioned Docker image to Azure Container Registry
6. Deploy the image to Azure App Service
7. Separate deployments by environment

---

## Branch and Environment Strategy

The pipeline supports three deployment environments:

| Branch | Environment | Azure DevOps Environment | Purpose |
|---|---|---|---|
| `develop` | `dev` | `sigia-dev` | Development |
| `pre` | `pre` | `sigia-pre` | Pre-production |
| `main` | `pro` | `sigia-pro` | Production |

Expected workflow:

```text
feature/* → Pull Request → main/pre/develop → environment deployment

Pull Requests only validate the backend.
Deployments only happen after changes are merged into the corresponding branch.

Safety Rules

The pipeline follows these rules:

Pull Requests never deploy.
Pull Requests never push images to ACR.
Docker builds are validated in Pull Requests.
Real deployments only happen after merge.
Each branch deploys only to its corresponding environment.
Production deployment is associated with the sigia-pro Azure DevOps Environment.

This prevents accidental deployments to production from development or pre-production branches.

Pipeline Structure

The pipeline is split into two main parts:

.pipelines/
├── backend-pipelines.yml
└── templates/
    └── deploy-backend-stage.yml

scripts/
└── post_pr_comment.sh
Main pipeline
.pipelines/backend-pipelines.yml

Responsible for:

Defining triggers
Running build and validation
Running PR feedback
Calling the deployment template for each environment
Deployment template
.pipelines/templates/deploy-backend-stage.yml

Reusable template used to deploy the backend to:

DEV
PRE
PRO

Each deployment stage receives its own parameters:

Azure DevOps Environment
ACR name
ACR login server
App Service name
Resource Group name
Branch that activates the deployment
Pipeline Stages
1. Build and Validate

Stage name:

BuildAndValidate

This stage runs for both Pull Requests and branch pushes.

It performs:

Checkout repository
Configure Java 21
Run tests
Package the backend JAR
Publish the JAR as a pipeline artifact
Validate Docker image build
Generate a backend summary
Comment the Pull Request when applicable
Java Setup

The pipeline uses Java 21:

versionSpec: "21"

This ensures the CI/CD environment uses the same Java version expected by the backend application.

Test Execution

Tests are executed with Maven:

./mvnw clean test

If any test fails, the pipeline stops.

Why this matters
Prevents broken code from being packaged
Ensures regressions are caught before deployment
Keeps Pull Request validation meaningful
Packaging

After tests pass, the backend is packaged:

./mvnw package -DskipTests

Tests are skipped here because they were already executed in the previous step.

The result is a JAR file generated under:

backend/target/
Artifact Publication

The compiled backend JAR is published as a pipeline artifact:

backend-jar
Why this matters

The deployment stages can reuse the same validated artifact instead of rebuilding the application again.

This improves:

Traceability
Reproducibility
Pipeline consistency
Docker Build Validation

The pipeline always validates the Docker image build:

docker build \
  -t sigia-backend:validation \
  -f backend/Dockerfile \
  backend

This runs also in Pull Requests.

Why this matters

It validates:

Dockerfile correctness
Build context
JAR inclusion
Startup script compatibility
Container packaging

No image is pushed to ACR during Pull Request validation.

Pull Request Feedback

When the pipeline runs in a Pull Request, it generates a summary like:

Backend pipeline result

Version: 1.0.123
Tests: SUCCESS
Package: SUCCESS
Docker build: SUCCESS
Push: SKIPPED in validation stage
Deploy: SKIPPED in PR

The summary is posted as a Pull Request comment using:

scripts/post_pr_comment.sh

This script uses the Azure DevOps REST API and requires the Build Service identity to have:

Contribute to pull requests

permission on the repository.

2. Environment Deployment Stages

Deployment stages are defined through the reusable template:

.pipelines/templates/deploy-backend-stage.yml

The pipeline includes three deployment stages:

DeployDev
DeployPre
DeployPro

Each stage only runs when its corresponding branch is updated outside a Pull Request.

Deployment Conditions

Each deployment stage runs only if:

The build stage succeeded
The execution is not a Pull Request
The source branch matches the environment branch

Examples:

refs/heads/develop → DeployDev
refs/heads/pre     → DeployPre
refs/heads/main    → DeployPro

This guarantees that each branch can only deploy to its own environment.

Docker Image Publishing

During a real deployment, the pipeline:

Logs in to the target ACR
Builds the Docker image
Tags the image with:
a versioned tag
latest
Pushes both tags to ACR

Example:

acrsigiaproswc.azurecr.io/sigia-backend:1.0.123
acrsigiaproswc.azurecr.io/sigia-backend:latest
Versioning Strategy

The pipeline uses this version format:

1.0.<BuildId>

Example:

1.0.123
Why this matters

Each deployed image can be traced back to a specific Azure DevOps pipeline execution.

This makes deployments easier to audit, debug and roll back.

App Service Deployment

The pipeline updates the App Service container image with the versioned image:

az webapp config container set \
  --name <app-service-name> \
  --resource-group <resource-group-name> \
  --docker-custom-image-name <acr-login-server>/sigia-backend:<version>

Then the App Service is restarted:

az webapp restart \
  --name <app-service-name> \
  --resource-group <resource-group-name>
Environment Configuration

Current production resources:

Component	Production
Resource Group	rg-sigia-pro-swc
ACR	acrsigiaproswc
ACR Login Server	acrsigiaproswc.azurecr.io
App Service	app-sigia-pro-swc
Azure DevOps Environment	sigia-pro

Prepared environment naming:

Environment	Resource Group	App Service	ACR
DEV	rg-sigia-dev-swc	app-sigia-dev-swc	acrsigiadevswc
PRE	rg-sigia-pre-swc	app-sigia-pre-swc	acrsigiapreswc
PRO	rg-sigia-pro-swc	app-sigia-pro-swc	acrsigiaproswc

At the time of delivery, production infrastructure has been deployed. DEV and PRE are supported by the pipeline structure and can be activated when their infrastructure exists.

Azure DevOps Environments

The backend pipeline uses Azure DevOps Environments:

sigia-dev
sigia-pre
sigia-pro

These environments provide:

Deployment history
Environment-level visibility
Approval gates
Manual checks

Production should require manual approval through:

sigia-pro
Docker Design

The backend Docker image uses:

eclipse-temurin:21-jre-jammy

The JAR is built in the pipeline and copied into the image.

Why build outside Docker?
Faster CI execution
Clear separation between build and runtime
Easier artifact reuse
Better traceability
Startup Script

The container starts through:

startup.sh

The script is responsible for starting the Spring Boot application and supporting runtime configuration.

The image also exposes the expected application port and Azure App Service SSH port.

Security Considerations

The pipeline follows these security practices:

No secrets are stored in the pipeline YAML
Azure authentication is handled through a Service Connection
Images are pushed to Azure Container Registry
Production deployment is protected by Azure DevOps Environment approvals
Pull Requests cannot deploy
Pull Requests cannot push images to ACR
Each branch is mapped to a specific environment
Required Permissions

The pipeline requires the Service Connection:

sc-azure-sigia

This identity needs permission to:

Push images to ACR
Update App Service container configuration
Restart the App Service

The App Service also needs permission to pull images from ACR, usually through:

AcrPull

assigned to its managed identity.

For PR comments, the Build Service requires:

Contribute to pull requests

on the backend repository.

Design Decisions
1. Separate validation from deployment

Pull Requests validate the backend but never deploy.

2. Build Docker image in Pull Requests

This catches container issues before merge.

3. Push images only after merge

This avoids polluting ACR with unmerged code.

4. Use versioned Docker tags

Each deployment references a specific build version.

5. Use templates for deployment

The deployment logic is reused across DEV, PRE and PRO.

6. Use Azure DevOps Environments

This gives approval control and deployment traceability.

Summary

The SIGIA backend pipeline implements a clean multi-environment CI/CD workflow:

Build validation
Test execution
JAR artifact publication
Docker build validation
Pull Request feedback
Versioned container publishing
Environment-specific deployments
Production approval support

It is aligned with a professional GitOps-style workflow where infrastructure and application deployments are controlled through branches, Pull Requests, and Azure DevOps Environments.