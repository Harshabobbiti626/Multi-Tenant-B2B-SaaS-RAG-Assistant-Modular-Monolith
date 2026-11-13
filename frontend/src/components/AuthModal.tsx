import React, { useState } from 'react';
import { useAuthStore } from '../store/useAuthStore';
import { X, Building2, Lock, Mail, UserCheck } from 'lucide-react';
import { UserRole } from '../types';
import { apiUrl } from '../lib/api';

interface AuthModalProps {
  isOpen: boolean;
  onClose: () => void;
}

export const AuthModal: React.FC<AuthModalProps> = ({ isOpen, onClose }) => {
  const { setAuth } = useAuthStore();
  const [isRegister, setIsRegister] = useState(false);
  const [tenantSlug, setTenantSlug] = useState('acme-corp');
  const [tenantName, setTenantName] = useState('Acme Corporation');
  const [email, setEmail] = useState('admin@acme.corp');
  const [password, setPassword] = useState('Password123!');
  const [role, setRole] = useState<UserRole>('ROLE_ADMIN');
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);

  if (!isOpen) return null;

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    setLoading(true);

    try {
      let resolvedTenantId: string;

      // 1. Resolve or create tenant
      let tenantRes = await fetch(apiUrl(`/api/v1/tenants/${tenantSlug}`));
      if (!tenantRes.ok) {
        // Register tenant if not found
        const createTenantRes = await fetch(apiUrl('/api/v1/tenants/register'), {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({
            name: tenantName || tenantSlug,
            slug: tenantSlug,
            tier: 'PRO',
          }),
        });
        if (!createTenantRes.ok) {
          const err = await createTenantRes.json();
          throw new Error(err.detail || 'Could not register tenant');
        }
        const createdTenant = await createTenantRes.json();
        resolvedTenantId = createdTenant.id;
      } else {
        const foundTenant = await tenantRes.json();
        resolvedTenantId = foundTenant.id;
      }

      // 2. Register or Login User
      let authEndpoint = isRegister ? apiUrl('/api/v1/auth/register') : apiUrl('/api/v1/auth/login');
      let payload = isRegister
        ? { tenantId: resolvedTenantId, email, password, role, firstName: 'Enterprise', lastName: 'User' }
        : { tenantId: resolvedTenantId, email, password };

      let authRes = await fetch(authEndpoint, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(payload),
      });

      if (!authRes.ok) {
        if (!isRegister) {
          // If login fails, try registering the initial admin user automatically
          const regRes = await fetch(apiUrl('/api/v1/auth/register'), {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({
              tenantId: resolvedTenantId,
              email,
              password,
              role: 'ROLE_ADMIN',
              firstName: 'Admin',
              lastName: 'User',
            }),
          });
          if (regRes.ok) {
            authRes = regRes;
          } else {
            const err = await authRes.json();
            throw new Error(err.detail || 'Authentication failed');
          }
        } else {
          const err = await authRes.json();
          throw new Error(err.detail || 'Registration failed');
        }
      }

      const authData = await authRes.json();
      setAuth(
        authData.token,
        {
          id: authData.userId,
          tenantId: authData.tenantId,
          email: authData.email,
          firstName: authData.firstName,
          lastName: authData.lastName,
          role: authData.role,
        },
        {
          id: resolvedTenantId,
          slug: tenantSlug,
          name: tenantName,
          tier: 'PRO',
          maxStorageMb: 5000,
          currentStorageBytes: 0,
        }
      );

      onClose();
    } catch (err: unknown) {
      const msg = err instanceof Error ? err.message : 'Authentication error';
      setError(msg);
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 backdrop-blur-sm p-4">
      <div className="bg-white w-full max-w-md rounded-xl shadow-xl border border-slate-200 overflow-hidden">
        <div className="flex items-center justify-between px-6 py-4 border-b border-slate-200">
          <div>
            <h3 className="text-base font-semibold text-slate-900">
              {isRegister ? 'Register Tenant & User' : 'Sign In to Workspace'}
            </h3>
            <p className="text-xs text-slate-500">Select tenant organization and enter credentials.</p>
          </div>
          <button onClick={onClose} className="p-1 rounded-lg text-slate-400 hover:text-slate-600 hover:bg-slate-100">
            <X className="h-5 w-5" />
          </button>
        </div>

        {error && (
          <div className="mx-6 mt-4 p-3 bg-rose-50 border border-rose-200 text-rose-700 text-xs rounded-lg">
            {error}
          </div>
        )}

        <form onSubmit={handleSubmit} className="p-6 space-y-4">
          {isRegister && (
            <div>
              <label className="block text-xs font-semibold text-slate-700 uppercase tracking-wider mb-1 flex items-center gap-1.5">
                <Building2 className="h-3.5 w-3.5 text-indigo-600" /> Organization Full Name
              </label>
              <input
                type="text"
                value={tenantName}
                onChange={(e) => setTenantName(e.target.value)}
                placeholder="e.g. Acme Corporation"
                className="w-full px-3 py-2 text-sm border border-slate-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-indigo-500"
                required
              />
            </div>
          )}

          <div>
            <label className="block text-xs font-semibold text-slate-700 uppercase tracking-wider mb-1 flex items-center gap-1.5">
              <Building2 className="h-3.5 w-3.5 text-indigo-600" /> Tenant Organization Slug
            </label>
            <input
              type="text"
              value={tenantSlug}
              onChange={(e) => setTenantSlug(e.target.value.toLowerCase().replace(/[^a-z0-9-]/g, ''))}
              placeholder="e.g. acme-corp"
              className="w-full px-3 py-2 text-sm border border-slate-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-indigo-500"
              required
            />
          </div>

          <div>
            <label className="block text-xs font-semibold text-slate-700 uppercase tracking-wider mb-1 flex items-center gap-1.5">
              <Mail className="h-3.5 w-3.5 text-indigo-600" /> Corporate Email
            </label>
            <input
              type="email"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              placeholder="name@company.com"
              className="w-full px-3 py-2 text-sm border border-slate-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-indigo-500"
              required
            />
          </div>

          <div>
            <label className="block text-xs font-semibold text-slate-700 uppercase tracking-wider mb-1 flex items-center gap-1.5">
              <Lock className="h-3.5 w-3.5 text-indigo-600" /> Password
            </label>
            <input
              type="password"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              placeholder="••••••••"
              className="w-full px-3 py-2 text-sm border border-slate-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-indigo-500"
              required
            />
          </div>

          {isRegister && (
            <div>
              <label className="block text-xs font-semibold text-slate-700 uppercase tracking-wider mb-1 flex items-center gap-1.5">
                <UserCheck className="h-3.5 w-3.5 text-indigo-600" /> Enterprise Role
              </label>
              <select
                value={role}
                onChange={(e) => setRole(e.target.value as UserRole)}
                className="w-full px-3 py-2 text-sm border border-slate-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-indigo-500 bg-white"
              >
                <option value="ROLE_ADMIN">Admin (Upload, Delete, Settings)</option>
                <option value="ROLE_EDITOR">Editor (Upload & Query)</option>
                <option value="ROLE_VIEWER">Viewer (Query Only)</option>
              </select>
            </div>
          )}

          <div className="pt-2">
            <button
              type="submit"
              disabled={loading}
              className="w-full py-2.5 px-4 bg-indigo-600 hover:bg-indigo-700 text-white font-medium text-sm rounded-lg transition shadow-sm disabled:opacity-50"
            >
              {loading ? 'Authenticating...' : isRegister ? 'Register & Enter Workspace' : 'Sign In'}
            </button>
          </div>

          <div className="text-center pt-2">
            <button
              type="button"
              onClick={() => setIsRegister(!isRegister)}
              className="text-xs text-indigo-600 hover:underline"
            >
              {isRegister ? 'Already have an account? Sign In' : 'Need a new tenant or account? Register here'}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
};
