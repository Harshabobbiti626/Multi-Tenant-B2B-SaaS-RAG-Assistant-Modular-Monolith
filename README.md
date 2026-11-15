# Enterprise Multi-Tenant B2B SaaS Workflow & RAG Assistant

> **Production-Grade Modular Monolith • Strict PostgreSQL RLS Multi-Tenancy • Asynchronous Document Ingestion • Real-Time Server-Sent Events (SSE) RAG Stream**

[![CI Quality Gate](https://github.com/Harshabobbiti626/Multi-Tenant-B2B-SaaS-RAG-Assistant-Modular-Monolith/actions/workflows/ci.yml/badge.svg)](https://github.com/Harshabobbiti626/Multi-Tenant-B2B-SaaS-RAG-Assistant-Modular-Monolith/actions/workflows/ci.yml)
[![Java 21 LTS](https://img.shields.io/badge/Java-21%20LTS-ED8B00?style=flat&logo=openjdk&logoColor=white)](https://adoptium.net)
[![Spring Boot 3.3.6](https://img.shields.io/badge/Spring%20Boot-3.3.6-6DB33F?style=flat&logo=springboot&logoColor=white)](https://spring.io/projects/spring-boot)
[![Spring AI](https://img.shields.io/badge/Spring%20AI-1.0.0--M2-6DB33F?style=flat&logo=spring&logoColor=white)](https://spring.io/projects/spring-ai)
[![PostgreSQL pgvector](https://img.shields.io/badge/PostgreSQL-16%20%2B%20pgvector-4169E1?style=flat&logo=postgresql&logoColor=white)](https://github.com/pgvector/pgvector)
[![Redis](https://img.shields.io/badge/Redis-7.2-DC382D?style=flat&logo=redis&logoColor=white)](https://redis.io)
[![RabbitMQ](https://img.shields.io/badge/RabbitMQ-3.13-FF6600?style=flat&logo=rabbitmq&logoColor=white)](https://www.rabbitmq.com)
[![MinIO S3](https://img.shields.io/badge/MinIO-S3%20Compatible-C72C48?style=flat&logo=minio&logoColor=white)](https://min.io)
[![Frontend](https://img.shields.io/badge/Frontend-React%2018%20%2B%20TS%20%2B%20Tailwind-61DAFB?style=flat&logo=react&logoColor=black)](https://react.dev)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)

---

## 1. Executive Summary & Problem Scope

Enterprise organizations deploying AI assistants against internal knowledge repositories face severe security, isolation, and throughput bottlenecks. Ad-hoc RAG prototypes routinely fail in production due to cross-tenant data leakage, thread exhaustion during PDF parsing, and latency timeouts from unbuffered LLM inference.

This platform implements a **hardened modular monolith** architecture designed for multi-tenant enterprise scale:

| Dimension | Before (Ad-Hoc / Naive Implementations) | After (This Enterprise Production Platform) |
| :--- | :--- | :--- |
| **Data Isolation** | Shared vector stores relying purely on application-level `WHERE` clauses, risking data leaks. | **Zero-Trust Multi-Tenancy**: Dynamic JWT `TenantContext` resolution, PostgreSQL Row-Level Security (RLS), and tenant-scoped composite indexes. |
| **Ingestion Pipeline** | Synchronous file parsing locking HTTP web threads, causing 504 gateway timeouts on large documents. | **Asynchronous Staged Pipeline**: Direct stream to MinIO S3, non-blocking ingestion queued via RabbitMQ with Dead Letter Queue (DLQ) retry policies. |
| **Search Precision** | Dense-only vector embeddings missing exact invoice numbers, product SKUs, and domain terms. | **Hybrid Retrieval**: pgvector HNSW cosine distance combined with trigram full-text lexical ranking, strictly partition-scoped by tenant ID. |
| **User Experience** | 10–20 second blocking HTTP calls while awaiting complete LLM generation. | **Real-Time SSE Streaming**: Token-by-token streaming via Server-Sent Events with periodic heartbeat frames (`: ping`) and automatic reconnection. |
| **Concurrency Safety** | Unbounded thread creation (`new Thread()`) leading to Out-Of-Memory (OOM) under concurrent loads. | **Bounded Thread Pools**: Dedicated `ragStreamExecutor` thread pool decorated with `TenantTaskDecorator` for seamless context propagation. |
| **Database Migrations** | Unversioned, manual SQL scripts causing schema drift across environments. | **Flyway Versioned Migrations**: Automated baseline schema (`V1`) and realistic seed data (`V2`) with zero-downtime execution. |
| **Tenant Rate Limiting** | Runaway queries from a single tenant degrading API throughput for all tenants (noisy neighbor problem). | **Distributed Redis Token-Bucket**: Tier-aware rate limiting and token consumption quota enforcement per tenant. |

---

## 2. System Architecture & Component Interactions

### High-Level Architecture Topology

```mermaid
flowchart TD
    subgraph ClientLayer["Frontend Client (React 18 + TypeScript + Vite + Tailwind + Zustand)"]
        UI_AUTH["Tenant Auth & Switcher"]
        UI_DOCS["Document Upload & Ingestion Monitor"]
        UI_CHAT["AI Copilot (Real-Time SSE Stream)"]
    end

    subgraph SecurityGateway["Spring Boot 3 Security & Tenant Filter Chain"]
        JWT_FILTER["JWT Token Validator"]
        TENANT_RESOLVER["TenantContextInterceptor\n(ThreadLocal Scope)"]
        RATE_LIMITER["Redis Token-Bucket Rate Limiter"]
    end

    subgraph ModularMonolith["Modular Monolith Core Platform (Java 21)"]
        MOD_TENANT["core-tenant\n(Tenant Entity, Quotas, Context)"]
        MOD_SEC["core-security\n(Spring Security, RBAC @PreAuthorize)"]
        MOD_DOC["module-document\n(MinIO S3 Storage, Apache Tika Parser)"]
        MOD_RAG["module-rag\n(Spring AI, pgvector Hybrid Search, SSE Controller)"]
        MOD_SCHED["module-scheduler\n(Quartz Ingestion Watchdog & Cleanup)"]
    end

    subgraph StorageInfra["Infrastructure & Persistence Layer"]
        POSTGRES[("PostgreSQL 16 + pgvector\n(Relational Data + RLS + 1536d Embeddings)")]
        REDIS[("Redis 7.2 Cache\n(Tenant Sessions & Rate Limiting)")]
        MINIO[("MinIO S3 Object Storage\n(Encrypted Raw PDFs & Office Docs)")]
        RABBIT[("RabbitMQ Message Broker\n(document.ingest.queue + DLQ)")]
    end

    subgraph AsyncWorkers["Asynchronous Worker Subsystem"]
        CONSUMER["Document Ingestion Consumer\n(Async Chunking & Token Counting)"]
        EMBEDDER["Spring AI Vector Embedder\n(OpenAI / Local Embeddings)"]
    end

    UI_AUTH --> JWT_FILTER
    UI_DOCS --> TENANT_RESOLVER
    UI_CHAT --> TENANT_RESOLVER

    JWT_FILTER --> TENANT_RESOLVER
    TENANT_RESOLVER --> RATE_LIMITER
    RATE_LIMITER --> MOD_DOC
    RATE_LIMITER --> MOD_RAG

    MOD_DOC --> MINIO
    MOD_DOC -->|Publish Task| RABBIT
    RABBIT --> CONSUMER
    CONSUMER --> EMBEDDER
    EMBEDDER -->|Store Chunks & Embeddings| POSTGRES

    MOD_RAG -->|HNSW Cosine + Trigram Query| POSTGRES
    MOD_RAG -->|Token Stream via SSE| UI_CHAT
    MOD_SCHED --> POSTGRES
```

---

## 3. Asynchronous Ingestion & RAG Data Flow

```mermaid
sequenceDiagram
    autonumber
    actor User as Enterprise User
    participant Frontend as React 18 Workspace
    participant API as Spring Boot RAG API
    participant MinIO as MinIO S3 Bucket
    participant Rabbit as RabbitMQ Broker
    participant Worker as Document Ingestion Worker
    participant DB as PostgreSQL (pgvector)
    participant LLM as Spring AI (OpenAI API)

    Note over User,Rabbit: Phase 1: Asynchronous Document Ingestion
    User->>Frontend: Drag & drop PDF/Word document
    Frontend->>API: POST /api/v1/documents (Multipart)
    API->>MinIO: Store raw document binary (UUID key)
    API->>DB: Insert document metadata (status: PENDING)
    API->>Rabbit: Publish IngestionEvent (docId, tenantId, s3Key)
    API-->>Frontend: 202 Accepted (Document queued)
    
    Rabbit->>Worker: Consume IngestionEvent
    Worker->>MinIO: Fetch raw file binary
    Worker->>Worker: Parse text (Apache Tika) & chunk by tokens
    Worker->>LLM: Generate dense vector embeddings (1536-dim)
    Worker->>DB: Batch insert document chunks & embeddings (tenant_id scoped)
    Worker->>DB: Update document status (status: PROCESSED)

    Note over User,LLM: Phase 2: Hybrid RAG Search & Real-Time SSE Stream
    User->>Frontend: Submit prompt: "Summarize Q3 procurement terms"
    Frontend->>API: POST /api/v1/chat/stream (SSE Request)
    API->>API: Validate JWT & bind TenantContext
    API->>DB: HNSW Cosine Similarity + Trigram Lexical Search (WHERE tenant_id = :id)
    DB-->>API: Return top-k contextual chunks
    API->>LLM: Stream prompt augmented with retrieved context
    loop Token Streaming
        LLM-->>API: Stream token delta
        API-->>Frontend: SSE Event: data: {"token": "..."}
    end
    API-->>Frontend: SSE Event: [DONE]
```

---

## 4. Quick Start in 3 Commands

### Prerequisites
- **Java 21 LTS** (`openjdk 21` or `Eclipse Temurin 21`)
- **Maven 3.9+**
- **Node.js 18+** & **npm 9+**
- **Docker Engine 24+** & **Docker Compose v2**

---

### Step 1: Boot Infrastructure Services

Spins up PostgreSQL 16 with the `pgvector` extension, Redis 7.2, RabbitMQ 3.13 with Management UI, and MinIO S3 storage:

```bash
docker compose -f docker/docker-compose.yml up -d
```

> **Verify Health**: Run `docker compose -f docker/docker-compose.yml ps` to confirm all 5 containers are running. MinIO automatically provisions the `saas-documents` bucket on boot.

---

### Step 2: Launch Backend Modular Monolith

Flyway automatically applies versioned migrations (`V1__init_saas_schema.sql` and `V2__seed_demo_data.sql`), setting up tables, RLS policies, HNSW indexes, and seeded tenant accounts:

```bash
cd backend
mvn clean spring-boot:run -pl app
```

- **Backend Health Check**: [http://localhost:8080/actuator/health](http://localhost:8080/actuator/health)
- **OpenAPI 3.0 Swagger UI**: [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html)

---

### Step 3: Launch React 18 Enterprise Workspace

```bash
cd frontend
npm install
npm run dev
```

- **Frontend Application**: [http://localhost:3000](http://localhost:3000)

---

### Seeded Enterprise Accounts (Flyway V2)

The application arrives pre-seeded with two isolated enterprise tenants for immediate multi-tenant testing:

| Tenant Slug | Organization Name | Role | Email | Password |
| :--- | :--- | :--- | :--- | :--- |
| `acme-corp` | Acme Corporation | `ROLE_ADMIN` | `admin@acme.com` | `Password123!` |
| `acme-corp` | Acme Corporation | `ROLE_EDITOR` | `analyst@acme.com` | `Password123!` |
| `globex` | Globex International | `ROLE_ADMIN` | `admin@globex.com` | `Password123!` |

> [!NOTE]
> Log in as `admin@acme.com` and upload documents, then log in as `admin@globex.com`. Strict PostgreSQL Row-Level Security ensures that Globex users can never discover or retrieve Acme Corporation's documents or vector chunks.

---

## 5. Modular Monolith Architecture

The backend is organized into strictly bounded modules with clear separation of concerns:

```
backend/
├── pom.xml                               # Parent multi-module POM (dependencyManagement)
├── core-tenant/                          # Domain context, TenantContext ThreadLocal, JPA entities
│   ├── src/main/java/.../tenant/
│   │   ├── context/                      # TenantContext, TenantTaskDecorator
│   │   ├── entity/                       # Tenant, SubscriptionTier
│   │   └── repository/                   # TenantRepository
├── core-security/                        # Multi-tenant JWT, Spring Security filter, RBAC
│   ├── src/main/java/.../security/
│   │   ├── jwt/                          # JwtTokenProvider, JwtAuthenticationFilter
│   │   ├── config/                       # SecurityConfig (@EnableMethodSecurity)
│   │   └── service/                      # CustomUserDetailsService
├── module-document/                      # Document storage, MinIO client, RabbitMQ pipelines
│   ├── src/main/java/.../document/
│   │   ├── service/                      # DocumentStorageService, Apache Tika Parser
│   │   ├── queue/                        # DocumentIngestProducer, DocumentIngestConsumer
│   │   └── entity/                       # Document, DocumentChunk
├── module-rag/                           # Spring AI integration, pgvector store, SSE streaming
│   ├── src/main/java/.../rag/
│   │   ├── controller/                   # ChatStreamController (SSE Endpoint)
│   │   ├── service/                      # RagRetrievalService, HybridSearchService
│   │   └── config/                       # RagAsyncConfig (Bounded ThreadPool)
├── module-scheduler/                     # Quartz scheduler for background audits
│   ├── src/main/java/.../scheduler/
│   │   ├── jobs/                         # StorageQuotaAuditJob, OrphanedFileCleanupJob
│   │   └── config/                       # QuartzConfig
└── app/                                  # SpringBootApplication bootstrapper
    ├── src/main/java/.../                # OpenAPI, TenantHealthIndicator, GlobalExceptionHandler
    └── src/main/resources/
        ├── application.yml               # Production YAML config with env overrides
        └── db/migration/                 # Flyway migrations (V1 schema, V2 seed)
```

---

## 6. Environment Variables Inventory

All critical configuration properties can be overridden through standard environment variables:

| Variable | Description | Default Value | Production Recommendation |
| :--- | :--- | :--- | :--- |
| `SPRING_PROFILES_ACTIVE` | Active Spring profile | `default` | `prod` |
| `DB_HOST` | PostgreSQL Database Host | `localhost` | Managed PostgreSQL (RDS / Cloud SQL) |
| `DB_PORT` | PostgreSQL Database Port | `5432` | `5432` |
| `DB_NAME` | PostgreSQL Database Name | `saas_rag_db` | Dedicated tenant database |
| `DB_USER` | PostgreSQL Username | `postgres` | Least-privileged database user |
| `DB_PASSWORD` | PostgreSQL Password | `postgrespassword` | Secret Manager / HashiCorp Vault |
| `REDIS_HOST` | Redis Server Host | `localhost` | Managed Redis Cluster / ElastiCache |
| `REDIS_PORT` | Redis Server Port | `6379` | `6379` |
| `RABBITMQ_HOST` | RabbitMQ Broker Host | `localhost` | Managed RabbitMQ (Amazon MQ) |
| `MINIO_ENDPOINT` | MinIO / S3 Object Storage API | `http://localhost:9000` | S3 endpoint or MinIO cluster |
| `MINIO_ACCESS_KEY` | MinIO S3 Access Key | `minioadmin` | AWS IAM / MinIO IAM Role |
| `MINIO_SECRET_KEY` | MinIO S3 Secret Key | `minioadminpassword` | Secret Manager |
| `JWT_SECRET` | 256-bit HMAC secret for JWT signing | `404E635266556A586E3272357538782F413F4428472B4B6250645367566B5970` | 64-char cryptographically random hex |
| `OPENAI_API_KEY` | OpenAI API Key for Embeddings/RAG | `demo-key` | OpenAI / Azure OpenAI Key |
| `CORS_ALLOWED_ORIGINS` | Permitted browser origins | `http://localhost:3000` | Explicit production domain(s) |

---

## 7. Core REST & SSE API Contract

### Authentication & Tenant Management

| Method | Endpoint | Description | Scope / Permissions |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/v1/tenants/register` | Provision new tenant organization | Public |
| `POST` | `/api/v1/auth/login` | Authenticate tenant user & obtain Bearer JWT | Public |
| `POST` | `/api/v1/auth/register` | Register new user within an active tenant | Public |
| `GET` | `/api/v1/auth/me` | Fetch authenticated user profile & tenant ID | `Bearer JWT` |
| `GET` | `/api/v1/tenants/current` | Retrieve current tenant's subscription & storage usage | `Bearer JWT` |

### Document Management & Ingestion

| Method | Endpoint | Description | Scope / Permissions |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/v1/documents` | Upload PDF/DOCX to MinIO & queue RabbitMQ ingestion | `ROLE_ADMIN`, `ROLE_EDITOR` |
| `GET` | `/api/v1/documents` | List all documents belonging to tenant | `All Tenant Roles` |
| `GET` | `/api/v1/documents/{id}/status` | Check asynchronous parsing & vectorization status | `All Tenant Roles` |
| `DELETE` | `/api/v1/documents/{id}` | Purge document metadata, MinIO binary, and vector chunks | `ROLE_ADMIN` |

### RAG Assistant & Real-Time SSE Stream

| Method | Endpoint | Description | Scope / Permissions |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/v1/chat/stream` | **Real-Time SSE Stream**: Streams token deltas from context | `All Tenant Roles` |
| `POST` | `/api/v1/chat/query` | Synchronous REST RAG completion | `All Tenant Roles` |
| `GET` | `/api/v1/chat/sessions` | Fetch multi-turn conversation sessions | `All Tenant Roles` |

#### Sample Server-Sent Events (SSE) Stream

```http
POST /api/v1/chat/stream HTTP/1.1
Host: localhost:8080
Authorization: Bearer <JWT_TOKEN>
Content-Type: application/json
Accept: text/event-stream

{
  "message": "What is our customer refund policy?",
  "sessionId": "4a72d3f1-0982-411a-8bb4-092b3a1651e0"
}
```

```
event: message
data: {"token":"Refunds "}

event: message
data: {"token":"must "}

event: message
data: {"token":"be requested "}

event: message
data: {"token":"within 30 days of purchase."}

event: done
data: [DONE]
```

---

## 8. Operational Troubleshooting Playbook

### 1. PostgreSQL `pgvector` Extension Missing
- **Symptom**: `ERROR: type "vector" does not exist` or `relation "document_chunks" does not exist`.
- **Cause**: Database instance does not have the `pgvector` extension compiled or enabled.
- **Remediation**: Use the official `pgvector/pgvector:pg16` Docker image provided in `docker/docker-compose.yml`. For external databases, execute:
  ```sql
  CREATE EXTENSION IF NOT EXISTS vector;
  CREATE EXTENSION IF NOT EXISTS "uuid-ossp";
  CREATE EXTENSION IF NOT EXISTS pg_trgm;
  ```

### 2. RabbitMQ Connection Failure on Startup
- **Symptom**: `org.springframework.amqp.AmqpConnectException: java.net.ConnectException: Connection refused`.
- **Cause**: Backend booted before RabbitMQ completed socket initialization.
- **Remediation**: Check container status with `docker compose -f docker/docker-compose.yml ps rabbitmq`. Wait 10 seconds for the healthcheck to turn healthy, or start RabbitMQ explicitly:
  ```bash
  docker compose -f docker/docker-compose.yml up -d rabbitmq
  ```

### 3. MinIO S3 Bucket `saas-documents` Missing
- **Symptom**: `io.minio.errors.ErrorResponseException: The specified bucket does not exist`.
- **Cause**: The initialization container did not complete before uploads were attempted.
- **Remediation**: The `saas-minio-init` container in Docker Compose creates this bucket automatically. To create manually via MinIO Client:
  ```bash
  docker exec -it saas-minio mc mb local/saas-documents
  ```

### 4. Reverse Proxy Closes SSE Stream (Premature Disconnect)
- **Symptom**: Client UI receives partial answers or displays `EventSource failed loading: net::ERR_INCOMPLETE_CHUNKED_ENCODING`.
- **Cause**: Intermediate proxy (Nginx, AWS ALB, Cloudflare) buffers responses or times out idle HTTP sockets.
- **Remediation**: In Nginx, configure `proxy_buffering off;` and `proxy_read_timeout 300s;` (already configured in `frontend/nginx.conf`). The backend automatically transmits `: ping` frames every 15 seconds to prevent network timeouts.

### 5. `TenantContext` Missing in Async Worker Pools
- **Symptom**: `IllegalStateException: No active tenant context found for current operation`.
- **Cause**: Code executed on a raw worker thread without copying the parent `ThreadLocal` context.
- **Remediation**: Always inject the managed `ragStreamExecutor` bean (which is decorated with `TenantTaskDecorator`) rather than creating unmanaged threads. For RabbitMQ listeners, ensure the message envelope's `tenantId` is set in `TenantContext.setTenantId(tenantId)` inside a `try-finally` block.

---

## 9. Repository Showcase Metadata & Discovery Tags

### GitHub About Description
*(Concise summary for the GitHub repository banner, under 350 characters)*:

```text
Enterprise multi-tenant B2B SaaS modular monolith (Java 21, Spring Boot 3.3, React 18) featuring strict PostgreSQL RLS isolation, async MinIO/RabbitMQ document ingestion, and real-time RAG with pgvector HNSW hybrid search and Server-Sent Events (SSE) streaming.
```

### Curated Discovery Topics & Tags
*(20 lowercase-hyphenated market tags for GitHub discovery & catalog indexing)*:

`spring-boot-3` • `java-21` • `multi-tenancy` • `enterprise-saas` • `pgvector` • `spring-ai` • `retrieval-augmented-generation` • `rag` • `server-sent-events` • `modular-monolith` • `react-18` • `typescript` • `tailwind-css` • `rabbitmq` • `minio-s3` • `postgresql` • `flyway` • `row-level-security` • `quartz-scheduler` • `redis`

```text
spring-boot-3, java-21, multi-tenancy, enterprise-saas, pgvector, spring-ai, retrieval-augmented-generation, rag, server-sent-events, modular-monolith, react-18, typescript, tailwind-css, rabbitmq, minio-s3, postgresql, flyway, row-level-security, quartz-scheduler, redis
```

---

## 10. License

This project is licensed under the terms of the [MIT License](LICENSE).
