export type UserRole = 'ROLE_ADMIN' | 'ROLE_EDITOR' | 'ROLE_VIEWER';

export type TenantTier = 'FREE' | 'PRO' | 'ENTERPRISE';

export interface User {
  id: string;
  tenantId: string;
  email: string;
  firstName?: string;
  lastName?: string;
  role: UserRole;
}

export interface Tenant {
  id: string;
  slug: string;
  name: string;
  tier: TenantTier;
  maxStorageMb: number;
  currentStorageBytes: number;
}

export type DocumentStatus = 'UPLOADED' | 'QUEUED' | 'PROCESSING' | 'EMBEDDED' | 'FAILED';

export interface DocumentItem {
  id: string;
  tenantId: string;
  title: string;
  fileKey: string;
  mimeType: string;
  fileSize: number;
  status: DocumentStatus;
  errorMessage?: string;
  chunkCount: number;
  createdAt: string;
}

export interface Citation {
  chunkId: string;
  documentId: string;
  documentTitle: string;
  chunkIndex: number;
  snippet: string;
}

export interface ChatMessage {
  id: string;
  sender: 'USER' | 'ASSISTANT';
  content: string;
  citations?: Citation[];
  timestamp: string;
}

