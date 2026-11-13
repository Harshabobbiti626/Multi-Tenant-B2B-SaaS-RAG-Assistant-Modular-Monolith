# Domain Model & Entity Specification

## Bounded Contexts

### 1. Tenant & Identity Context (`core-tenant`, `core-security`)
- **Tenant**: Represents an isolated enterprise client organization.
  - Attributes: `id` (UUID), `slug` (String, unique), `name` (String), `status` (ACTIVE, SUSPENDED), `tier` (FREE, PRO, ENTERPRISE), `maxStorageMb` (Long), `createdAt` (Instant).
- **User**: Member of an enterprise tenant.
  - Attributes: `id` (UUID), `tenantId` (UUID), `email` (String), `passwordHash` (String), `role` (ADMIN, EDITOR, VIEWER), `createdAt` (Instant).

### 2. Document & Storage Context (`module-document`)
- **Document**: Uploaded file metadata and processing state.
  - Attributes: `id` (UUID), `tenantId` (UUID), `title` (String), `fileKey` (String, MinIO path), `mimeType` (String), `fileSize` (Long), `status` (UPLOADED, QUEUED, PROCESSING, EMBEDDED, FAILED), `errorMessage` (String), `chunkCount` (Integer), `checksumSha256` (String), `createdAt` (Instant).
- **DocumentChunk**: Text segment and its vector representation.
  - Attributes: `id` (UUID), `tenantId` (UUID), `documentId` (UUID), `chunkIndex` (Integer), `content` (Text), `embedding` (vector(1536)), `metadata` (JSONB: pageNumber, tokenCount).

### 3. RAG & Conversation Context (`module-rag`)
- **ChatSession**: Multi-turn conversation bounded to a tenant and user.
  - Attributes: `id` (UUID), `tenantId` (UUID), `userId` (UUID), `title` (String), `createdAt` (Instant).
- **ChatMessage**: Single turn query or generated response.
  - Attributes: `id` (UUID), `sessionId` (UUID), `tenantId` (UUID), `sender` (USER, ASSISTANT), `content` (Text), `citedChunkIds` (UUID[]), `createdAt` (Instant).

### 4. Scheduler & Maintenance Context (`module-scheduler`)
- **IngestionAudit**: Tracks asynchronous processing duration and failure retries.
- **QuotaUsage**: Aggregated daily tokens and storage consumption per tenant.

