# SIGIA Backend

Backend service for **SIGIA**, an incident management platform designed to support incident registration, classification, messaging, attachments and role-based access.

The backend is built with **Java 21** and packaged as a Docker container for deployment on **Azure App Service**. It integrates with Azure services provisioned through the SIGIA infrastructure repository, including Azure SQL, Azure Storage, Azure Key Vault, Azure OpenAI, Application Insights and Azure Container Registry.

---

## Purpose

This repository contains the backend application of SIGIA.

Its main responsibilities are:

- User authentication and JWT-based access control
- User profile retrieval
- Incident management
- Catalog and reference data access
- Message handling
- Attachment handling
- Integration with Azure OpenAI for intelligent incident support
- Integration with Azure Storage for file persistence
- Integration with Azure SQL Database for relational data

---

## Technology Stack

- Java 21
- Spring Boot
- Maven
- Docker
- Azure App Service for Linux
- Azure SQL Database
- Azure Blob Storage
- Azure Key Vault
- Azure OpenAI
- Azure Application Insights
- Azure Container Registry
- Azure DevOps Pipelines

---

## Repository Structure

```text
.
├── backend/
│   ├── src/
│   ├── pom.xml
│   ├── mvnw
│   ├── Dockerfile
│   ├── startup.sh
│   ├── sshd_config
│   └── ...
│
├── .pipelines/
│   ├── backend-pipelines.yml
│   └── templates/
│       └── deploy-backend-stage.yml
│
├── scripts/
│   └── post_pr_comment.sh
│
└── README.md
Main Components
backend/

Contains the Spring Boot backend application.

Relevant files:

pom.xml → Maven project configuration
Dockerfile → container image definition
startup.sh → startup script used by the container
sshd_config → SSH configuration required for Azure App Service custom containers
src/ → backend source code
.pipelines/

Contains the Azure DevOps CI/CD definition.

The main pipeline is:

.pipelines/backend-pipelines.yml

The deployment logic is separated into a reusable template:

.pipelines/templates/deploy-backend-stage.yml

This allows the backend to support multiple environments using the same deployment pattern.

scripts/

Contains reusable helper scripts.

Current script:

scripts/post_pr_comment.sh

Used by the pipeline to publish backend validation summaries as Pull Request comments.

Environment Strategy

The backend pipeline is prepared for three environments:

Branch	Environment	Azure DevOps Environment
develop	DEV	sigia-dev
pre	PRE	sigia-pre
main	PRO	sigia-pro

Expected workflow:

feature/* → Pull Request → main/pre/develop → deployment

Pull Requests only validate the backend.
Deployments only happen after merge.

Production Environment

Current production resources are deployed in Azure under:

Component	Name
Resource Group	rg-sigia-pro-swc
App Service	app-sigia-pro-swc
Azure Container Registry	acrsigiaproswc
Azure SQL Server	sql-sigia-pro-swc
Azure SQL Database	sqldb-sigia-pro
Key Vault	kv-sigia-pro-swc
Storage Account	stsigiaproswc
Azure OpenAI Account	oai-sigia-pro-swc
OpenAI Deployment	incident-classifier
Region	swedencentral
Local Development

From the repository root:

cd backend

Run tests:

./mvnw clean test

Package the application:

./mvnw package -DskipTests

Run locally:

./mvnw spring-boot:run
Docker Build

The backend can be packaged as a Docker image.

From the repository root:

cd backend
./mvnw package -DskipTests

Then build the image:

docker build -t sigia-backend:local -f backend/Dockerfile backend

Run locally:

docker run -p 8080:8080 sigia-backend:local
CI/CD Pipeline

The backend uses Azure DevOps Pipelines.

Main pipeline file:

.pipelines/backend-pipelines.yml

The pipeline performs:

Java 21 setup
Maven test execution
JAR packaging
Docker build validation
Pull Request feedback
Docker image push to Azure Container Registry
Azure App Service deployment
Environment-specific deployment through templates

Deployment template:

.pipelines/templates/deploy-backend-stage.yml

Pipeline details are documented separately in the backend CI/CD pipeline documentation.

Deployment Flow
Pull Request

When a Pull Request targets develop, pre or main, the pipeline:

Runs backend tests
Packages the JAR
Validates Docker image build
Publishes a validation summary
Adds a comment to the Pull Request

It does not push images or deploy.

Merge to Environment Branch

When changes are merged:

Branch	Action
develop	Deploy to DEV
pre	Deploy to PRE
main	Deploy to PRO

Production deployment is associated with the Azure DevOps Environment:

sigia-pro

This enables approval gates and deployment traceability.

Configuration

The backend is configured through environment variables and Azure App Service application settings.

Secrets should not be stored in the repository.

Sensitive values should come from:

Azure Key Vault
App Service configuration
Managed Identity where applicable

Typical configuration areas:

Database connection
JWT secret
Azure Storage
Azure OpenAI endpoint and deployment
Application Insights
Spring profile
CORS / allowed origins
Security Notes
No secrets should be committed to the repository.
Authentication is based on JWT.
Production secrets are stored in Azure Key Vault.
The application is deployed as a container to Azure App Service.
Container images are stored in Azure Container Registry.
Production deployment is controlled through Azure DevOps Environments.
Pull Requests cannot deploy to Azure.
Pull Requests cannot push images to ACR.
Related Repositories

SIGIA is split into separate repositories:

Repository	Purpose
sigia-infra-azure	Azure infrastructure with Terraform
sigia-modules	Reusable Terraform modules
sigia-backend	Backend service
sigia-frontend	Web frontend
sigia-android	Android application
Current Status

The backend repository is prepared for:

Multi-environment CI/CD
Docker-based deployment
Azure App Service hosting
ACR image publishing
Pull Request validation
Production deployment through Azure DevOps

The production infrastructure has already been provisioned through Terraform and is ready to host the backend container.