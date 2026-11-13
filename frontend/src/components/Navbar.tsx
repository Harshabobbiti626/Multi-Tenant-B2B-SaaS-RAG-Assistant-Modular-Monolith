import React from 'react';
import { useAuthStore } from '../store/useAuthStore';
import { Building2, Shield, User, LogOut } from 'lucide-react';

interface NavbarProps {
  onOpenAuth: () => void;
}

export const Navbar: React.FC<NavbarProps> = ({ onOpenAuth }) => {
  const { user, tenant, logout } = useAuthStore();

  return (
    <header className="h-16 border-b border-slate-200 bg-white px-6 flex items-center justify-between sticky top-0 z-30">
      <div className="flex items-center gap-3">
        <div className="h-9 w-9 rounded-lg bg-indigo-600 flex items-center justify-center text-white font-bold shadow-sm">
          <Shield className="h-5 w-5" />
        </div>
        <div>
          <h1 className="font-semibold text-slate-900 leading-tight">Enterprise Multi-Tenant SaaS</h1>
          <p className="text-xs text-slate-500 font-mono">pgvector RAG & Async Ingestion Pipeline</p>
        </div>
      </div>

      <div className="flex items-center gap-4">
        {tenant && (
          <div className="hidden md:flex items-center gap-2 px-3 py-1.5 rounded-full bg-slate-100 border border-slate-200 text-xs font-medium text-slate-700">
            <Building2 className="h-3.5 w-3.5 text-indigo-500" />
            <span>Tenant: <strong className="text-slate-900">{tenant.name || tenant.slug}</strong></span>
            <span className="text-[10px] px-1.5 py-0.5 rounded bg-indigo-50 text-indigo-700 uppercase font-semibold">
              {tenant.tier}
            </span>
          </div>
        )}

        {user ? (
          <div className="flex items-center gap-3">
            <div className="flex items-center gap-2 text-sm text-slate-700">
              <div className="h-8 w-8 rounded-full bg-slate-200 flex items-center justify-center text-slate-700 font-semibold text-xs">
                {user.email.substring(0, 2).toUpperCase()}
              </div>
              <span className="hidden sm:inline font-medium">{user.email}</span>
              <span className="text-xs px-2 py-0.5 rounded-full bg-emerald-100 text-emerald-800 font-medium">
                {user.role.replace('ROLE_', '')}
              </span>
            </div>
            <button
              onClick={logout}
              title="Logout"
              className="p-2 rounded-lg text-slate-500 hover:text-rose-600 hover:bg-slate-100 transition-colors"
            >
              <LogOut className="h-4 w-4" />
            </button>
          </div>
        ) : (
          <button
            onClick={onOpenAuth}
            className="flex items-center gap-2 px-4 py-2 rounded-lg bg-indigo-600 text-white font-medium text-sm hover:bg-indigo-700 transition shadow-sm"
          >
            <User className="h-4 w-4" />
            <span>Sign In / Select Tenant</span>
          </button>
        )}
      </div>
    </header>
  );
};

