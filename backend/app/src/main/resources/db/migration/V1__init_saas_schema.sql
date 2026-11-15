-- ============================================================================
-- V1__init_saas_schema.sql
-- Enterprise Multi-Tenant Modular Monolith Schema Definition
-- Includes pgvector, Trigram Full-Text Search, and Row-Level Security
-- ============================================================================

-- Ensure Required Extensions are Enabled
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";
CREATE EXTENSION IF NOT EXISTS "vector";
CREATE EXTENSION IF NOT EXISTS "pg_trgm";

-- Ensure Multi-Tenant Application Schema Exists
CREATE SCHEMA IF NOT EXISTS app;

-- 1. Tenants Table
CREATE TABLE IF NOT EXISTS app.tenants (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    name VARCHAR(255) NOT NULL,
    slug VARCHAR(100) NOT NULL UNIQUE,
    tier VARCHAR(50) NOT NULL DEFAULT 'FREE',
    status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE',
    storage_quota_bytes BIGINT NOT NULL DEFAULT 524288000, -- 500 MB default
    rate_limit_per_minute INT NOT NULL DEFAULT 60,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_tenants_slug ON app.tenants(slug);
CREATE INDEX IF NOT EXISTS idx_tenants_status ON app.tenants(status);

-- 2. Users Table
CREATE TABLE IF NOT EXISTS app.users (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    tenant_id UUID NOT NULL REFERENCES app.tenants(id) ON DELETE CASCADE,
    email VARCHAR(255) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    full_name VARCHAR(255),
    role VARCHAR(50) NOT NULL DEFAULT 'VIEWER',
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_tenant_user_email UNIQUE (tenant_id, email)
);

CREATE INDEX IF NOT EXISTS idx_users_tenant_id ON app.users(tenant_id);
CREATE INDEX IF NOT EXISTS idx_users_email ON app.users(email);

-- 3. Documents Table
CREATE TABLE IF NOT EXISTS app.documents (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    tenant_id UUID NOT NULL REFERENCES app.tenants(id) ON DELETE CASCADE,
    title VARCHAR(255) NOT NULL,
    original_filename VARCHAR(255) NOT NULL,
    file_key VARCHAR(500) NOT NULL,
    content_type VARCHAR(100),
    file_size_bytes BIGINT NOT NULL,
    status VARCHAR(50) NOT NULL DEFAULT 'UPLOADED',
    chunk_count INT DEFAULT 0,
    error_message VARCHAR(1000),
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_documents_tenant_status ON app.documents(tenant_id, status);
CREATE INDEX IF NOT EXISTS idx_documents_tenant_created ON app.documents(tenant_id, created_at DESC);

-- 4. Document Chunks Table with Vector Embeddings
CREATE TABLE IF NOT EXISTS app.document_chunks (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    tenant_id UUID NOT NULL REFERENCES app.tenants(id) ON DELETE CASCADE,
    document_id UUID NOT NULL REFERENCES app.documents(id) ON DELETE CASCADE,
    chunk_index INT NOT NULL,
    content TEXT NOT NULL,
    token_count INT,
    embedding vector(1536), -- Standard OpenAI/Embedding model dimension
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_chunks_tenant_doc ON app.document_chunks(tenant_id, document_id);
CREATE INDEX IF NOT EXISTS idx_chunks_doc_index ON app.document_chunks(document_id, chunk_index);

-- pgvector HNSW Index for Cosine Similarity Searches
CREATE INDEX IF NOT EXISTS idx_chunks_embedding_hnsw 
ON app.document_chunks USING hnsw (embedding vector_cosine_ops)
WITH (m = 16, ef_construction = 64);

-- Trigram GIN Index for Fast Lexical/Fuzzy Text Retrieval
CREATE INDEX IF NOT EXISTS idx_chunks_content_trgm 
ON app.document_chunks USING gin (content gin_trgm_ops);

-- 5. Chat Sessions Table
CREATE TABLE IF NOT EXISTS app.chat_sessions (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    tenant_id UUID NOT NULL REFERENCES app.tenants(id) ON DELETE CASCADE,
    user_id UUID NOT NULL,
    title VARCHAR(255),
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_sessions_tenant_user ON app.chat_sessions(tenant_id, user_id);

-- 6. Chat Messages Table
CREATE TABLE IF NOT EXISTS app.chat_messages (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    session_id UUID NOT NULL REFERENCES app.chat_sessions(id) ON DELETE CASCADE,
    tenant_id UUID NOT NULL REFERENCES app.tenants(id) ON DELETE CASCADE,
    sender VARCHAR(50) NOT NULL,
    content TEXT NOT NULL,
    cited_chunk_ids TEXT,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_messages_session_id ON app.chat_messages(session_id);
CREATE INDEX IF NOT EXISTS idx_messages_tenant_created ON app.chat_messages(tenant_id, created_at DESC);

-- ============================================================================
-- Row-Level Security (RLS) Enablement & Tenant Isolation Policies
-- ============================================================================
ALTER TABLE app.users ENABLE ROW LEVEL SECURITY;
ALTER TABLE app.documents ENABLE ROW LEVEL SECURITY;
ALTER TABLE app.document_chunks ENABLE ROW LEVEL SECURITY;
ALTER TABLE app.chat_sessions ENABLE ROW LEVEL SECURITY;
ALTER TABLE app.chat_messages ENABLE ROW LEVEL SECURITY;

-- Note: RLS policies verify against current_setting('app.current_tenant_id', true)
-- When superuser/admin connects without setting the variable, system-level bypass applies if needed
DROP POLICY IF EXISTS tenant_isolation_documents ON app.documents;
CREATE POLICY tenant_isolation_documents ON app.documents
    FOR ALL
    USING (
        current_setting('app.current_tenant_id', true) IS NULL 
        OR current_setting('app.current_tenant_id', true) = '' 
        OR tenant_id = current_setting('app.current_tenant_id', true)::uuid
    );

DROP POLICY IF EXISTS tenant_isolation_chunks ON app.document_chunks;
CREATE POLICY tenant_isolation_chunks ON app.document_chunks
    FOR ALL
    USING (
        current_setting('app.current_tenant_id', true) IS NULL 
        OR current_setting('app.current_tenant_id', true) = '' 
        OR tenant_id = current_setting('app.current_tenant_id', true)::uuid
    );

DROP POLICY IF EXISTS tenant_isolation_sessions ON app.chat_sessions;
CREATE POLICY tenant_isolation_sessions ON app.chat_sessions
    FOR ALL
    USING (
        current_setting('app.current_tenant_id', true) IS NULL 
        OR current_setting('app.current_tenant_id', true) = '' 
        OR tenant_id = current_setting('app.current_tenant_id', true)::uuid
    );

DROP POLICY IF EXISTS tenant_isolation_messages ON app.chat_messages;
CREATE POLICY tenant_isolation_messages ON app.chat_messages
    FOR ALL
    USING (
        current_setting('app.current_tenant_id', true) IS NULL 
        OR current_setting('app.current_tenant_id', true) = '' 
        OR tenant_id = current_setting('app.current_tenant_id', true)::uuid
    );

