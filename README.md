# Enterprise Multi-Tenant B2B SaaS Workflow & RAG Assistant

### Production-Grade Modular Monolith Architecture

[![CI Quality Gate](https://github.com/Harshabobbiti626/Multi-Tenant-B2B-SaaS-RAG-Assistant-Modular-Monolith/actions/workflows/ci.yml/badge.svg)](https://github.com/Harshabobbiti626/Multi-Tenant-B2B-SaaS-RAG-Assistant-Modular-Monolith/actions/workflows/ci.yml)
[![Java 21 LTS](https://img.shields.io/badge/Java-21%20LTS-orange.svg)](https://adoptium.net)
[![Spring Boot 3.3.6](https://img.shields.io/badge/Spring%20Boot-3.3.6-brightgreen.svg)](https://spring.io/projects/spring-boot)
[![Spring AI](https://img.shields.io/badge/Spring%20AI-1.0.0--M2-blue.svg)](https://spring.io/projects/spring-ai)
[![PostgreSQL pgvector](https://img.shields.io/badge/PostgreSQL-16%20%2B%20pgvector-blue.svg)](https://github.com/pgvector/pgvector)
[![React 18 TypeScript](https://img.shields.io/badge/Frontend-React%2018%20%2B%20TS%20%2B%20Tailwind-61dafb.svg)](https://react.dev)

---

## 1. Executive Summary & Problem Scope

Enterprise organizations requiring AI assistance face critical security, performance, and compliance challenges when querying corporate knowledge bases:

| Challenge             | Before (Baseline / Ad-Hoc Implementations)                                                              | After (This Enterprise Platform)                                                                                                                      |
| :-------------------- | :------------------------------------------------------------------------------------------------------ | :---------------------------------------------------------------------------------------------------------------------------------------------------- |
| **Data Isolation**    | Shared vector stores without tenant segregation risk cross-tenant data leaks and compliance violations. | **Strict Tenant Isolation**: Dynamic tenant resolution from JWT claims, PostgreSQL Row-Level Security (RLS), and tenant-scoped composite indexes.     |
| **Ingestion Latency** | Synchronous PDF parsing locks HTTP server threads and leads to timeout failures on files > 10MB.        | **Asynchronous Staged Pipeline**: Direct upload to MinIO S3, non-blocking ingestion queued via RabbitMQ with Dead Letter Queue (DLQ) retry semantics. |
| **Search Precision**  | Dense vector search alone struggles with domain acronyms, invoice numbers, and error codes.             | **Hybrid RRF Search**: Lexical full-text search combined with pgvector cosine distance, filtered strictly by tenant ID.                               |
| **User Experience**   | Users wait 10+ seconds for batch LLM responses, leading to perceived system freezing.                   | **Real-Time SSE Streaming**: Token-by-token streaming via Server-Sent Events with heartbeat ping frames and auto-reconnection.                        |
| **Cost Control**      | Runaway tenant queries exhaust corporate OpenAI token quotas.                                           | **Redis Token-Bucket Rate Limiter**: Enforces quota and rate limits per tenant subscription tier.                                                     |

---

## 2. System Architecture

```mermaid
flowchart TD
    subgraph Client["Frontend (React 18 + Vite + TS + Tailwind + Zustand)"]
        UI_AUTH["Auth & Tenant Selector"]
        UI_DOCS["Document Upload & Ingestion Monitor"]
        UI_CHAT["RAG AI Assistant (Streaming SSE)"]
    end

    subgraph Gateway["Spring Boot 3 Security & Multi-Tenant Gateway"]
        AUTH_FILTER["JWT & RBAC Security Filter"]
        TENANT_INT["Tenant Context Interceptor"]
        RATE_LIMIT["Redis Per-Tenant Rate Limiter"]
    end

    subgraph CorePlatform["Modular Monolith Core"]
        MOD_TENANT["core-tenant\n(Tenant Resolver, Subscription Quotas)"]
        MOD_SEC["core-security\n(JWT, RBAC @PreAuthorize)"]
        MOD_DOC["module-document\n(Upload, MinIO Storage, Tika Parser)"]
        MOD_RAG["module-rag\n(Spring AI, Hybrid Search, SSE Controller)"]
        MOD_SCHED["module-scheduler\n(Quartz Document/Token Cleanup)"]
    end

    subgraph StorageInfra["Infrastructure Layer"]
        POSTGRES[("PostgreSQL 16 + pgvector\n(Relational Metadata + RLS + Embeddings)")]
        REDIS[("Redis Cache\n(Tenant Sessions & Rate Limiting)")]
        MINIO[("MinIO / AWS S3\n(Raw PDFs, DOCX, Invoices)")]
        RABBIT[("RabbitMQ Broker\n(document.ingest.queue & DLQ)")]
    end

    subgraph Workers["Async Worker Engine"]
        CONSUMER["Document Ingestion Consumer\n(Text Chunking & Token Counting)"]
        EMBEDDER["Spring AI Vector Embedder\n(OpenAI / Local Embeddings)"]
    end

    UI_AUTH --> AUTH_FILTER
    UI_DOCS --> TENANT_INT
    UI_CHAT --> TENANT_INT

    AUTH_FILTER --> TENANT_INT
    TENANT_INT --> RATE_LIMIT
    RATE_LIMIT --> MOD_DOC
    RATE_LIMIT --> MOD_RAG

    MOD_DOC --> MINIO
    MOD_DOC -->|Publish Ingest Job| RABBIT
    RABBIT --> CONSUMER
    CONSUMER --> EMBEDDER
    EMBEDDER -->|Vector + Chunks| POSTGRES

    MOD_RAG -->|Hybrid Retrieval RRF| POSTGRES
    MOD_RAG -->|Stream LLM Tokens| UI_CHAT
    MOD_SCHED --> POSTGRES
```

---

## 3. Quick Start in 3 Commands

### 1. Spin up Infrastructure (PostgreSQL 16 + pgvector, Redis, RabbitMQ, MinIO)

```bash
docker compose -f docker/docker-compose.yml up -d
```

### 2. Build & Launch Backend Platform (Java 21 + Spring Boot 3)

```bash
cd backend
mvn clean spring-boot:run -pl app
```

_API Swagger Documentation: [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html)_

### 3. Launch Frontend Enterprise Workspace (React 18 + Vite)

```bash
cd frontend
npm install
npm run dev
```

_Access UI at: [http://localhost:3000](http://localhost:3000)_

### Seeded Enterprise Accounts (Flyway V2 Seed)
| Tenant Slug | Organization | Role | Email | Password |
| :--- | :--- | :--- | :--- | :--- |
| `acme-corp` | Acme Corporation | `ADMIN` | `admin@acme.com` | `Password123!` |
| `acme-corp` | Acme Corporation | `EDITOR` | `analyst@acme.com` | `Password123!` |
| `globex` | Globex International | `ADMIN` | `admin@globex.com` | `Password123!` |

---

## 4. Modular Monolith Codebase Structure

```
├── .github/
│   ├── workflows/ci.yml             # GitHub Actions CI Quality Gate
│   ├── pull_request_template.md     # PR Quality & Isolation Checklist
│   └── ISSUE_TEMPLATE/              # Structured Feature & Bug Reports
├── docker/
│   ├── docker-compose.yml           # PostgreSQL pgvector, Redis, RabbitMQ, MinIO
│   └── postgres/init-db.sql         # DB schema, pgvector and uuid extensions
├── backend/
│   ├── pom.xml                      # Parent multi-module build configuration
│   ├── core-tenant/                 # TenantContext, ThreadLocal, TaskDecorator, Tenant JPA
│   ├── core-security/               # JWT token provider, RBAC (@PreAuthorize), Auth service
│   ├── module-document/             # MinIO S3 integration, Apache Tika, RabbitMQ Ingest & DLQ
│   ├── module-rag/                  # Spring AI ChatClient, Hybrid pgvector search, SSE Controller
│   ├── module-scheduler/            # Quartz Scheduler (Orphan file cleanup, Storage audits)
│   └── app/                         # SpringBootApplication, OpenAPI, Global Exception Handler
├── frontend/                        # React 18, TypeScript, Tailwind CSS, Zustand, SSE Stream
└── README.md
```

---

## 5. Environment Variables & Configuration

| Variable           | Description                       | Default                 |
| :----------------- | :-------------------------------- | :---------------------- |
| `DB_HOST`          | PostgreSQL Database Host          | `localhost`             |
| `DB_PORT`          | PostgreSQL Database Port          | `5432`                  |
| `DB_NAME`          | Database Name                     | `saas_rag_db`           |
| `DB_USER`          | PostgreSQL Username               | `postgres`              |
| `DB_PASSWORD`      | PostgreSQL Password               | `postgrespassword`      |
| `REDIS_HOST`       | Redis Server Host                 | `localhost`             |
| `REDIS_PORT`       | Redis Server Port                 | `6379`                  |
| `RABBITMQ_HOST`    | RabbitMQ Broker Host              | `localhost`             |
| `MINIO_ENDPOINT`   | MinIO / S3 Object Storage API     | `http://localhost:9000` |
| `MINIO_ACCESS_KEY` | MinIO Access Key                  | `minioadmin`            |
| `MINIO_SECRET_KEY` | MinIO Secret Key                  | `minioadminpassword`    |
| `OPENAI_API_KEY`   | OpenAI API Key for Embeddings/RAG | `demo-key`              |

---

## 6. Core REST & SSE API Endpoints

| Method   | Endpoint                   | Description                                        | Auth / Scope                |
| :------- | :------------------------- | :------------------------------------------------- | :-------------------------- |
| `POST`   | `/api/v1/tenants/register` | Provision new tenant organization                  | Public                      |
| `POST`   | `/api/v1/auth/login`       | Authenticate tenant user & obtain JWT              | Public                      |
| `POST`   | `/api/v1/auth/register`    | Register new user within tenant                    | Public                      |
| `GET`    | `/api/v1/auth/me`          | Fetch active user session & tenant ID              | `Bearer JWT`                |
| `GET`    | `/api/v1/tenants/current`  | Retrieve storage quota and tier usage              | `Bearer JWT`                |
| `POST`   | `/api/v1/documents`        | Upload document to MinIO & queue ingestion         | `ROLE_ADMIN`, `ROLE_EDITOR` |
| `GET`    | `/api/v1/documents`        | List all documents belonging to tenant             | `All Roles`                 |
| `DELETE` | `/api/v1/documents/{id}`   | Purge document, MinIO file & vector chunks         | `ROLE_ADMIN`                |
| `POST`   | `/api/v1/chat/stream`      | **Real-Time SSE Stream** answering from doc chunks | `All Roles`                 |
| `POST`   | `/api/v1/chat/query`       | Standard synchronous REST RAG query                | `All Roles`                 |
| `GET`    | `/api/v1/chat/sessions`    | Fetch multi-turn conversation sessions             | `All Roles`                 |

---

## 7. Troubleshooting Playbook

### 1. `TenantContext` Missing or `IllegalStateException` in Async Task

- **Symptom**: Background threads throw `No active tenant context found for current operation`.
- **Fix**: Ensure the async executor uses `TenantTaskDecorator` (configured in `com.enterprise.saas.config.AsyncConfig`). For RabbitMQ listeners, ensure `TenantContext.setTenantId(message.tenantId())` is called in `try-finally`.

### 2. RabbitMQ Connection Refused on Startup

- **Symptom**: `BrokerUnreachableException: None of the specified endpoints were reachable`.
- **Fix**: Run `docker compose -f docker/docker-compose.yml up -d rabbitmq` and wait 10 seconds for the healthcheck to pass before starting the backend.

### 3. MinIO Bucket Not Found

- **Symptom**: `io.minio.errors.ErrorResponseException: The specified bucket does not exist`.
- **Fix**: The container `saas-minio-init` automatically creates the bucket `saas-documents`. Alternatively, run:
  ```bash
  docker exec -it saas-minio mc mb local/saas-documents
  ```

### 4. SSE Chat Stream Disconnects After 30 Seconds

- **Symptom**: Client proxy closes idle SSE HTTP stream.
- **Fix**: The backend emits `: ping` comments every 15 seconds to keep the socket alive. Ensure reverse proxies (Nginx/Cloudflare) have `proxy_read_timeout 300s;` and `proxy_buffering off;`.

### 5. PostgreSQL pgvector Extension Missing

- **Symptom**: `ERROR: type "vector" does not exist`.
- **Fix**: Ensure you are running the `pgvector/pgvector:pg16` Docker image, which preinstalls the extension. Execute `CREATE EXTENSION IF NOT EXISTS vector;` if running against an external PostgreSQL instance.

---

## 8. GitHub Repository Showcase Metadata

- **About Description**:
  > _Enterprise-grade Multi-Tenant B2B SaaS platform & RAG assistant built with Java 21, Spring Boot 3, Spring AI, PostgreSQL (pgvector), Redis, RabbitMQ, and React 18 TypeScript with shadcn/ui. Features tenant isolation, async document ingestion pipelines, hybrid vector search, and real-time SSE streaming._
- **Repository Topics**:
  `multi-tenancy`, `saas`, `spring-boot-3`, `spring-ai`, `java-21`, `pgvector`, `postgresql`, `rag`, `rabbitmq`, `redis`, `minio`, `react`, `typescript`, `shadcn-ui`, `tailwind-css`, `server-sent-events`, `enterprise-software`, `modular-monolith`, `quartz-scheduler`.
