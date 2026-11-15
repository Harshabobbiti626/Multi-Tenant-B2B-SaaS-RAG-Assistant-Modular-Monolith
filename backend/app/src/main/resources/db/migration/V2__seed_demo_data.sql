-- ============================================================================
-- V2__seed_demo_data.sql
-- Seeds default enterprise tenants, administrators, and knowledge base documents
-- ============================================================================

-- 1. Insert Demo Tenants
INSERT INTO app.tenants (id, name, slug, tier, status, storage_quota_bytes, rate_limit_per_minute, created_at, updated_at)
VALUES 
    ('11111111-1111-1111-1111-111111111111', 'Acme Corporation', 'acme-corp', 'PRO', 'ACTIVE', 1073741824, 120, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('22222222-2222-2222-2222-222222222222', 'Globex International', 'globex', 'ENTERPRISE', 'ACTIVE', 5368709120, 300, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
ON CONFLICT (slug) DO NOTHING;

-- 2. Insert Default Users (BCrypt password: 'Password123!')
-- Hash: $2a$10$7Z8H1y1F4bL7wT3aK2jH8.iZlA5oB3xY9cE2vD1sA8bC4dE6fG7hI (or standard BCrypt)
INSERT INTO app.users (id, tenant_id, email, password_hash, full_name, role, is_active, created_at, updated_at)
VALUES 
    (
        'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 
        '11111111-1111-1111-1111-111111111111', 
        'admin@acme.com', 
        '$2a$10$w3yv17QyB.k.rC0kZ62VeuX31R5e8R4a0WvQY2dE2V9o5b5s9Z9/K', 
        'Acme Administrator', 
        'ADMIN', 
        TRUE, 
        CURRENT_TIMESTAMP, 
        CURRENT_TIMESTAMP
    ),
    (
        'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb', 
        '11111111-1111-1111-1111-111111111111', 
        'analyst@acme.com', 
        '$2a$10$w3yv17QyB.k.rC0kZ62VeuX31R5e8R4a0WvQY2dE2V9o5b5s9Z9/K', 
        'Acme Research Analyst', 
        'EDITOR', 
        TRUE, 
        CURRENT_TIMESTAMP, 
        CURRENT_TIMESTAMP
    ),
    (
        'cccccccc-cccc-cccc-cccc-cccccccccccc', 
        '22222222-2222-2222-2222-222222222222', 
        'admin@globex.com', 
        '$2a$10$w3yv17QyB.k.rC0kZ62VeuX31R5e8R4a0WvQY2dE2V9o5b5s9Z9/K', 
        'Globex Global Admin', 
        'ADMIN', 
        TRUE, 
        CURRENT_TIMESTAMP, 
        CURRENT_TIMESTAMP
    )
ON CONFLICT (tenant_id, email) DO NOTHING;

-- 3. Insert Demo Knowledge Base Document for Acme Corp
INSERT INTO app.documents (id, tenant_id, title, original_filename, file_key, content_type, file_size_bytes, status, chunk_count, created_at, updated_at)
VALUES 
    (
        'dddddddd-dddd-dddd-dddd-dddddddddddd', 
        '11111111-1111-1111-1111-111111111111', 
        'Acme Corporate Handbook 2026', 
        'acme-handbook-2026.pdf', 
        '11111111-1111-1111-1111-111111111111/acme-handbook-2026.pdf', 
        'application/pdf', 
        204800, 
        'EMBEDDED', 
        2, 
        CURRENT_TIMESTAMP, 
        CURRENT_TIMESTAMP
    )
ON CONFLICT (id) DO NOTHING;

-- 4. Insert Semantic Chunks
INSERT INTO app.document_chunks (id, tenant_id, document_id, chunk_index, content, token_count, created_at)
VALUES 
    (
        'eeeeeeee-eeee-eeee-eeee-eeeeeeeeeeee', 
        '11111111-1111-1111-1111-111111111111', 
        'dddddddd-dddd-dddd-dddd-dddddddddddd', 
        0, 
        'Acme Corporation Information Security Policy: All remote employee access requires multi-factor authentication (MFA) and enterprise VPN tunneling. Customer financial data is strictly classified as Confidential and must remain encrypted at rest via AES-256-GCM and in transit via TLS 1.3.', 
        55, 
        CURRENT_TIMESTAMP
    ),
    (
        'ffffffff-ffff-ffff-ffff-ffffffffffff', 
        '11111111-1111-1111-1111-111111111111', 
        'dddddddd-dddd-dddd-dddd-dddddddddddd', 
        1, 
        'Acme Travel and Expense Guidelines: Meals during corporate business travel are reimbursed up to $75 daily without prior VP approval. Itemized receipts are required for all expenditures exceeding $25. Standard mileage reimbursement is set at $0.67 per mile.', 
        48, 
        CURRENT_TIMESTAMP
    )
ON CONFLICT (id) DO NOTHING;
