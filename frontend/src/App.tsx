import React, { useState, useEffect } from 'react';
import { Navbar } from './components/Navbar';
import { DocumentTable } from './components/DocumentTable';
import { ChatAssistant } from './components/ChatAssistant';
import { DocumentUploadModal } from './components/DocumentUploadModal';
import { AuthModal } from './components/AuthModal';
import { useAuthStore } from './store/useAuthStore';
import { useDocumentStore } from './store/useDocumentStore';
import { 
  FileUp, 
  Database, 
  Cpu, 
  Layers, 
  HardDrive, 
  Lock, 
  ExternalLink,
  BookOpen
} from 'lucide-react';

export const App: React.FC = () => {
  const { user, token, tenant } = useAuthStore();
  const { fetchDocuments } = useDocumentStore();

  const [isAuthOpen, setIsAuthOpen] = useState(false);
  const [isUploadOpen, setIsUploadOpen] = useState(false);

  useEffect(() => {
    if (token && tenant) {
      fetchDocuments(token, tenant.id);
      const interval = setInterval(() => {
        fetchDocuments(token, tenant.id);
      }, 5000);
      return () => clearInterval(interval);
    }
  }, [token, tenant, fetchDocuments]);

  // Compute storage usage percentage
  const storageUsedMb = tenant ? (tenant.currentStorageBytes / (1024 * 1024)).toFixed(1) : '0';
  const storageMaxMb = tenant?.maxStorageMb || 5000;
  const storagePercent = tenant ? Math.min(100, Math.round((Number(storageUsedMb) / storageMaxMb) * 100)) : 0;

  return (
    <div className="min-h-screen bg-slate-50 flex flex-col font-sans">
      <Navbar onOpenAuth={() => setIsAuthOpen(true)} />

      {/* Main Container */}
      <main className="flex-1 max-w-7xl w-full mx-auto p-6 md:p-8 space-y-6">
        {/* Banner / Architecture Highlights */}
        <div className="bg-gradient-to-r from-slate-900 via-indigo-950 to-slate-900 rounded-2xl p-6 text-white shadow-lg relative overflow-hidden">
          <div className="relative z-10 max-w-3xl">
            <div className="inline-flex items-center gap-1.5 px-3 py-1 rounded-full bg-indigo-500/20 text-indigo-300 text-xs font-medium border border-indigo-500/30 mb-3">
              <Layers className="h-3.5 w-3.5" />
              <span>Modular Monolith Architecture • Java 21 + Spring Boot 3 + Spring AI</span>
            </div>
            <h2 className="text-2xl font-bold tracking-tight">
              Enterprise Multi-Tenant Knowledge Hub & RAG Copilot
            </h2>
            <p className="text-slate-300 text-sm mt-2 leading-relaxed">
              Strict row/schema tenant isolation with PostgreSQL pgvector. Asynchronous file parsing via 
              MinIO & RabbitMQ workers, delivering real-time streaming answers through Server-Sent Events (SSE).
            </p>
          </div>

          <div className="mt-6 pt-4 border-t border-slate-800 grid grid-cols-2 sm:grid-cols-4 gap-4 text-xs">
            <div className="flex items-center gap-2 text-slate-300">
              <Database className="h-4 w-4 text-emerald-400" />
              <span>PostgreSQL 16 + pgvector</span>
            </div>
            <div className="flex items-center gap-2 text-slate-300">
              <Cpu className="h-4 w-4 text-cyan-400" />
              <span>RabbitMQ 3.13 + DLQ</span>
            </div>
            <div className="flex items-center gap-2 text-slate-300">
              <HardDrive className="h-4 w-4 text-amber-400" />
              <span>MinIO S3 Document Store</span>
            </div>
            <div className="flex items-center gap-2 text-slate-300">
              <Lock className="h-4 w-4 text-purple-400" />
              <span>RBAC & Tenant Isolation</span>
            </div>
          </div>
        </div>

        {/* Tenant Quota & Actions Bar */}
        {tenant && (
          <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
            <div className="bg-white p-5 rounded-xl border border-slate-200 shadow-sm flex flex-col justify-between">
              <div className="flex items-center justify-between text-xs text-slate-500 mb-1">
                <span className="font-medium uppercase tracking-wider">Tenant Storage Quota</span>
                <span>{storageUsedMb} MB / {storageMaxMb} MB</span>
              </div>
              <div className="w-full bg-slate-100 rounded-full h-2.5 overflow-hidden">
                <div
                  className="bg-indigo-600 h-2.5 rounded-full transition-all duration-500"
                  style={{ width: `${Math.max(5, storagePercent)}%` }}
                />
              </div>
              <span className="text-[11px] text-slate-400 mt-2 font-mono">
                {storagePercent}% capacity utilized across all uploaded artifacts
              </span>
            </div>

            <div className="bg-white p-5 rounded-xl border border-slate-200 shadow-sm flex items-center justify-between">
              <div>
                <span className="text-xs text-slate-500 font-medium uppercase tracking-wider block">
                  Active User Role
                </span>
                <span className="text-lg font-semibold text-slate-900">
                  {user?.role.replace('ROLE_', '') || 'Guest'}
                </span>
                <p className="text-xs text-slate-400 mt-0.5">
                  {user?.role === 'ROLE_ADMIN' ? 'Full upload, deletion & tenant control' : 'Knowledge query & document viewing'}
                </p>
              </div>
              <div className="h-10 w-10 rounded-lg bg-emerald-50 text-emerald-600 flex items-center justify-center font-bold">
                ✓
              </div>
            </div>

            <div className="bg-white p-5 rounded-xl border border-slate-200 shadow-sm flex items-center justify-between">
              <div>
                <span className="text-xs text-slate-500 font-medium uppercase tracking-wider block">
                  API & Documentation
                </span>
                <a
                  href="/swagger-ui.html"
                  target="_blank"
                  rel="noreferrer"
                  className="text-sm font-semibold text-indigo-600 hover:text-indigo-800 flex items-center gap-1 mt-1"
                >
                  <span>OpenAPI Swagger UI</span>
                  <ExternalLink className="h-3.5 w-3.5" />
                </a>
                <p className="text-xs text-slate-400 mt-0.5">Explore RFC 7807 endpoints & schemas</p>
              </div>
              <div className="h-10 w-10 rounded-lg bg-indigo-50 text-indigo-600 flex items-center justify-center">
                <BookOpen className="h-5 w-5" />
              </div>
            </div>
          </div>
        )}

        {/* Dual-Pane Core Workspace */}
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-6">
          {/* Document Management Pane (Left 7 cols) */}
          <section className="lg:col-span-7 space-y-4">
            <div className="flex items-center justify-between">
              <div>
                <h3 className="text-base font-semibold text-slate-900">Enterprise Documents</h3>
                <p className="text-xs text-slate-500">Corporate knowledge base artifacts partitioned by tenant ID.</p>
              </div>

              {user?.role !== 'ROLE_VIEWER' && (
                <button
                  onClick={() => {
                    if (!user) setIsAuthOpen(true);
                    else setIsUploadOpen(true);
                  }}
                  className="flex items-center gap-2 px-3.5 py-2 bg-indigo-600 text-white rounded-lg text-xs font-semibold hover:bg-indigo-700 transition shadow-sm"
                >
                  <FileUp className="h-4 w-4" />
                  <span>Upload Document</span>
                </button>
              )}
            </div>

            <DocumentTable />
          </section>

          {/* RAG Assistant Pane (Right 5 cols) */}
          <section className="lg:col-span-5 space-y-4">
            <ChatAssistant />
          </section>
        </div>
      </main>

      {/* Modals */}
      <DocumentUploadModal isOpen={isUploadOpen} onClose={() => setIsUploadOpen(false)} />
      <AuthModal isOpen={isAuthOpen} onClose={() => setIsAuthOpen(false)} />

      {/* Footer */}
      <footer className="border-t border-slate-200 bg-white py-4 text-center text-xs text-slate-400">
        Enterprise Multi-Tenant B2B SaaS • Spring Boot 3 Modular Monolith • pgvector RAG Pipeline
      </footer>
    </div>
  );
};

