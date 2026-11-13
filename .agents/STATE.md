# Project State: Enterprise Multi-Tenant B2B SaaS Workflow & RAG Assistant

## Status
- **Current Phase**: Phase 1 - Foundation, Modular Monolith & Scaffolding
- **Active Task**: Scaffolding GitHub lifecycle, Docker infrastructure, Maven parent + modules, and Frontend Vite configuration
- **Repository**: [Multi-Tenant-B2B-SaaS-RAG-Assistant-Modular-Monolith](https://github.com/Harshabobbiti626/Multi-Tenant-B2B-SaaS-RAG-Assistant-Modular-Monolith)

## Architectural Stack
- **Backend**: Java 21 LTS, Spring Boot 3.3.4, Spring AI 1.0.0-M2, Hibernate 6 Multi-Tenancy, Quartz Scheduler
- **Data & Vector**: PostgreSQL 16 + pgvector, Redis 7 (Token Bucket Rate Limiting), RabbitMQ 3.13 (Async Ingestion + DLQ), MinIO S3
- **Frontend**: React 18, TypeScript 5, Vite 5, Tailwind CSS, shadcn/ui components, Zustand state management
- **Architecture**: Modular Monolith (`backend/core-tenant`, `backend/core-security`, `backend/module-document`, `backend/module-rag`, `backend/module-scheduler`, `backend/app`)

## Execution Progress
- [x] Phase 0: Approved Architectural Plan & Gap Analysis
- [ ] Phase 1: Foundation, Docker Infrastructure & GitHub Hygiene (`.github/`, `docker-compose.yml`, parent pom)
- [ ] Phase 2: Core Multi-Tenancy & Security Engine (`core-tenant`, `core-security`, JWT & RLS)
- [ ] Phase 3: Document Ingestion Pipeline (`module-document`, MinIO, RabbitMQ, Tika, Chunker)
- [ ] Phase 4: Spring AI RAG Engine & SSE Real-Time Streaming (`module-rag`, pgvector, Hybrid RRF search)
- [ ] Phase 5: React Enterprise Workspace (`frontend/` Dashboard, Ingestion monitor, Streaming Chat)
- [ ] Phase 6: End-to-End Integration Tests & Verification
