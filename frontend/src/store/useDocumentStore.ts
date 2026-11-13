import { create } from 'zustand';
import { DocumentItem } from '../types';
import { apiUrl } from '../lib/api';

interface DocumentState {
  documents: DocumentItem[];
  isLoading: boolean;
  error: string | null;
  fetchDocuments: (token: string, tenantId: string) => Promise<void>;
  uploadDocument: (token: string, tenantId: string, file: File, title: string) => Promise<boolean>;
  deleteDocument: (token: string, tenantId: string, id: string) => Promise<boolean>;
}

export const useDocumentStore = create<DocumentState>((set, get) => ({
  documents: [],
  isLoading: false,
  error: null,

  fetchDocuments: async (token: string, tenantId: string) => {
    set({ isLoading: true, error: null });
    try {
      const response = await fetch(apiUrl('/api/v1/documents'), {
        headers: {
          Authorization: `Bearer ${token}`,
          'X-Tenant-ID': tenantId,
        },
      });
      if (!response.ok) throw new Error('Failed to load documents');
      const data: DocumentItem[] = await response.json();
      set({ documents: data, isLoading: false });
    } catch (err: unknown) {
      const msg = err instanceof Error ? err.message : 'Unknown error';
      set({ error: msg, isLoading: false });
    }
  },

  uploadDocument: async (token: string, tenantId: string, file: File, title: string) => {
    try {
      const formData = new FormData();
      formData.append('file', file);
      if (title) formData.append('title', title);

      const response = await fetch(apiUrl('/api/v1/documents'), {
        method: 'POST',
        headers: {
          Authorization: `Bearer ${token}`,
          'X-Tenant-ID': tenantId,
        },
        body: formData,
      });

      if (!response.ok) {
        const errorData = await response.json().catch(() => ({}));
        throw new Error(errorData.detail || 'Upload failed');
      }

      await get().fetchDocuments(token, tenantId);
      return true;
    } catch (err) {
      console.error(err);
      return false;
    }
  },

  deleteDocument: async (token: string, tenantId: string, id: string) => {
    try {
      const response = await fetch(apiUrl(`/api/v1/documents/${id}`), {
        method: 'DELETE',
        headers: {
          Authorization: `Bearer ${token}`,
          'X-Tenant-ID': tenantId,
        },
      });
      if (!response.ok) throw new Error('Delete failed');
      set((state) => ({
        documents: state.documents.filter((d) => d.id !== id),
      }));
      return true;
    } catch (err) {
      console.error(err);
      return false;
    }
  },
}));

