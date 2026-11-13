import React from 'react';
import { useAuthStore } from '../store/useAuthStore';
import { useDocumentStore } from '../store/useDocumentStore';
import { DocumentItem } from '../types';
import { FileText, Trash2, Clock, CheckCircle2, AlertTriangle, Loader2 } from 'lucide-react';

export const DocumentTable: React.FC = () => {
  const { user, token, tenant } = useAuthStore();
  const { documents, isLoading, deleteDocument } = useDocumentStore();

  const getStatusBadge = (status: DocumentItem['status']) => {
    switch (status) {
      case 'EMBEDDED':
        return (
          <span className="inline-flex items-center gap-1 px-2.5 py-0.5 rounded-full text-xs font-medium bg-emerald-100 text-emerald-800">
            <CheckCircle2 className="h-3 w-3" /> Ready & Embedded
          </span>
        );
      case 'PROCESSING':
        return (
          <span className="inline-flex items-center gap-1 px-2.5 py-0.5 rounded-full text-xs font-medium bg-blue-100 text-blue-800 animate-pulse">
            <Loader2 className="h-3 w-3 animate-spin" /> Chunking & Parsing
          </span>
        );
      case 'QUEUED':
        return (
          <span className="inline-flex items-center gap-1 px-2.5 py-0.5 rounded-full text-xs font-medium bg-amber-100 text-amber-800">
            <Clock className="h-3 w-3" /> Queued in RabbitMQ
          </span>
        );
      case 'FAILED':
        return (
          <span className="inline-flex items-center gap-1 px-2.5 py-0.5 rounded-full text-xs font-medium bg-rose-100 text-rose-800">
            <AlertTriangle className="h-3 w-3" /> Processing Failed
          </span>
        );
      default:
        return (
          <span className="inline-flex items-center gap-1 px-2.5 py-0.5 rounded-full text-xs font-medium bg-slate-100 text-slate-800">
            Uploaded
          </span>
        );
    }
  };

  const handleDelete = async (docId: string) => {
    if (!token || !tenant) return;
    if (confirm('Are you sure you want to delete this document and all its vector embeddings?')) {
      await deleteDocument(token, tenant.id, docId);
    }
  };

  return (
    <div className="bg-white rounded-xl border border-slate-200 overflow-hidden shadow-sm">
      <div className="overflow-x-auto">
        <table className="w-full text-left text-sm text-slate-600">
          <thead className="bg-slate-50 text-xs uppercase tracking-wider text-slate-500 font-semibold border-b border-slate-200">
            <tr>
              <th className="px-6 py-3.5">Document Title</th>
              <th className="px-6 py-3.5">Status</th>
              <th className="px-6 py-3.5">Size</th>
              <th className="px-6 py-3.5">Chunks</th>
              <th className="px-6 py-3.5">Uploaded</th>
              {user?.role === 'ROLE_ADMIN' && <th className="px-6 py-3.5 text-right">Actions</th>}
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-200">
            {isLoading && documents.length === 0 ? (
              <tr>
                <td colSpan={6} className="px-6 py-8 text-center text-slate-400">
                  <Loader2 className="h-6 w-6 animate-spin mx-auto mb-2 text-indigo-500" />
                  Loading documents...
                </td>
              </tr>
            ) : documents.length === 0 ? (
              <tr>
                <td colSpan={6} className="px-6 py-8 text-center text-slate-400">
                  No documents found in this workspace. Upload your first enterprise document above!
                </td>
              </tr>
            ) : (
              documents.map((doc) => (
                <tr key={doc.id} className="hover:bg-slate-50/70 transition-colors">
                  <td className="px-6 py-4 font-medium text-slate-900 flex items-center gap-2">
                    <FileText className="h-4 w-4 text-indigo-600 flex-shrink-0" />
                    <span className="truncate max-w-xs">{doc.title}</span>
                  </td>
                  <td className="px-6 py-4">{getStatusBadge(doc.status)}</td>
                  <td className="px-6 py-4 text-slate-500">{(doc.fileSize / 1024).toFixed(1)} KB</td>
                  <td className="px-6 py-4 text-slate-700 font-mono text-xs">{doc.chunkCount || 0} chunks</td>
                  <td className="px-6 py-4 text-slate-500 text-xs">
                    {new Date(doc.createdAt).toLocaleDateString()}
                  </td>
                  {user?.role === 'ROLE_ADMIN' && (
                    <td className="px-6 py-4 text-right">
                      <button
                        onClick={() => handleDelete(doc.id)}
                        className="text-slate-400 hover:text-rose-600 p-1 rounded transition"
                        title="Delete Document"
                      >
                        <Trash2 className="h-4 w-4" />
                      </button>
                    </td>
                  )}
                </tr>
              ))
            )}
          </tbody>
        </table>
      </div>
    </div>
  );
};

