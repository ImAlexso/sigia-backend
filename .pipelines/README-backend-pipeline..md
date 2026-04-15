# Backend CI/CD Pipeline — Project 9263

This document describes the CI/CD pipeline used to build, test, package, containerize, and deploy the backend application to Azure.

The pipeline is designed to be **reliable**, **environment-aware**, and **safe by default**, ensuring that only validated and versioned artifacts reach production.

---

## Overview

The backend pipeline automates the full lifecycle of application delivery:

1. Build and test the application
2. Generate a reusable artifact (JAR)
3. Build a Docker image
4. Push the image to Azure Container Registry (ACR)
5. Provide feedback in Pull Requests
6. Deploy the versioned container to Azure App Service

---

## Pipeline Stages

### 1. Build, Test, Package and Docker

This stage ensures code quality and generates all necessary artifacts.

---

### Java Setup

- Uses **Java 21**
- Ensures consistent runtime across environments

---

### Test Execution

```bash
./mvnw clean test
```

- Runs before packaging
- Fails the pipeline if any test fails

#### Why this matters

- Guarantees code correctness before build
- Prevents broken artifacts from being generated

---

### Packaging

```bash
./mvnw package -DskipTests
```

- Generates the backend JAR
- Skips tests since they were already executed

---

### Artifact Publication

The pipeline publishes the compiled JAR:

- Artifact name: `backend-jar-<version>`

#### Why this matters

- The artifact can be reused independently
- Enables traceability and reproducibility

---

### Docker Image Build

```bash
docker build -t <image>:<version> -t <image>:latest
```

- Builds image using the generated JAR
- Creates two tags:
  - Versioned tag (immutable)
  - `latest` for convenience

#### Important behavior

- Runs **also in Pull Requests**

#### Why this matters

- Validates Dockerfile correctness early
- Prevents runtime issues after merge

---

### Push to Azure Container Registry (ACR)

```bash
docker push <image>:<version>
docker push <image>:latest
```

#### Behavior

- Executed **only outside Pull Requests**

#### Why this matters

- Prevents polluting the registry with unmerged code
- Keeps registry clean and production-ready

---

### PR Feedback

A summary is generated and posted in the Pull Request:

Example content:

```text
Version: 1.0.12345
Tests: SUCCESS
Build: SUCCESS
Artifact: SUCCESS
Docker: SUCCESS
Push: SKIPPED (PR)
```

#### Implementation

- Uses shared script: `post_pr_comment.sh`
- Publishes pipeline result via Azure DevOps REST API

---

## 2. Deployment Stage

This stage deploys the backend to Azure App Service.

---

### Deployment Behavior

- Runs only if:
  - Build stage succeeded
  - Execution is NOT a Pull Request

---

### Deployment Mechanism

```bash
az webapp config container set \
  --docker-custom-image-name <image>:<version>
```

- Updates the App Service container image
- Deploys a **specific version**, not `latest`

---

### Why this matters

- Ensures deterministic deployments
- Avoids unexpected changes from mutable tags
- Enables rollback by selecting previous versions

---

## Versioning Strategy

```text
1.0.<BuildId>
```

Example:

```text
1.0.12345
```

### Characteristics

- Unique per pipeline execution
- Traceable to build logs
- Suitable for CI/CD environments

---

## Docker Design

### Base Image

```dockerfile
eclipse-temurin:21-jre-jammy
```

- Lightweight runtime image
- No build tools included

---

### Execution Model

- JAR is built in pipeline, not inside container
- Container is only responsible for execution

---

### Startup Script

```bash
java -jar /app/app.jar
```

- Ensures controlled startup
- Supports additional runtime configuration via `JAVA_OPTS`

---

### SSH Support (Azure-specific)

The container includes an SSH server:

- Required for Azure App Service custom containers
- Allows remote diagnostics and debugging

---

## Security Considerations

- No secrets stored in pipeline
- Uses Azure Service Connection for authentication
- Container images are versioned and traceable
- Deployment avoids mutable tags

---

## Design Decisions

### 1. Build Outside Docker

- Faster builds
- Better control over dependencies
- Reusable artifact (JAR)

---

### 2. Always Build Docker Image

- Detects Dockerfile issues early
- Ensures container consistency

---

### 3. Conditional Push

- Avoids polluting ACR with unmerged code

---

### 4. Versioned Deployment

- Guarantees reproducibility
- Enables rollback

---

### 5. Reusable PR Comment Script

- Shared with Terraform pipeline
- Consistent developer experience

---

## Summary

This pipeline implements a **robust backend delivery workflow**:

- Code validation via tests
- Artifact generation and reuse
- Containerization
- Controlled deployment
- PR feedback integration

It follows best practices for:

- CI/CD pipelines
- Container-based deployments
- Azure App Service integration
- DevOps automation

---

## Future Improvements (Optional)

- Add semantic versioning from Git tags
- Add container security scanning (Trivy / Snyk)
- Add post-deploy health checks
- Implement rollback automation
- Add multi-environment deployment strategy (dev/pre/pro)

---
