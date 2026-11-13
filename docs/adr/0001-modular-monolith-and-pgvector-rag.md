# ADR 0001: Modular Monolith Architecture with pgvector RAG Assistant

## Status

Accepted

## Context

Enterprise B2B SaaS applications handling corporate documents require strict multi-tenant isolation, high asynchronous throughput, and verifiable conversational AI retrieval without the operational overhead of managing multiple disparate microservices in early and growth stages.

## Decision

1. **Architecture**: Implement a **Modular Monolith** pattern in Spring Boot 3 with well-defined bounded modules:
   - `core-tenant`: Tenant isolation, ThreadLocal context propagation, and subscription quotas.
   - `core-security`: JWT authentication provider, method security `@PreAuthorize`, and RBAC.
   - `module-document`: MinIO S3 storage, Apache Tika extraction, and RabbitMQ async workers.
   - `module-rag`: pgvector hybrid retrieval and Server-Sent Events (SSE) streaming chat.
   - `module-scheduler`: Quartz housekeeping (orphan document recovery and storage audits).
   - `app`: Unified Spring Boot runner and OpenAPI gateway.
2. **Database & Vector Store**: Single PostgreSQL 16 cluster with `pgvector` and Row-Level Security (RLS) rather than an external vector database, keeping relational metadata and embeddings transactionally consistent.
3. **Queue & Workers**: RabbitMQ with a Dead Letter Queue (`saas.document.ingest.dlq`) and 3 exponential retry attempts for document ingestion resilience.
4. **Streaming Protocol**: Server-Sent Events (SSE) with 15-second heartbeat ping frames to prevent corporate proxy disconnects.

## Consequences

- **Pros**: Zero cross-service network hops, single ACID transactional boundary, rapid onboarding, simplified CI/CD, and low cloud operational cost.
- **Cons**: If a single module requires extreme scaling independent of others, extraction into a standalone microservice may be required in Phase 2.
