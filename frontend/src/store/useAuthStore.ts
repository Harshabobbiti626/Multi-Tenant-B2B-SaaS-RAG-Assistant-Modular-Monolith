import { create } from 'zustand';
import { User, Tenant } from '../types';

interface AuthState {
  token: string | null;
  user: User | null;
  tenant: Tenant | null;
  setAuth: (token: string, user: User, tenant?: Tenant) => void;
  setTenant: (tenant: Tenant) => void;
  logout: () => void;
}

export const useAuthStore = create<AuthState>((set) => ({
  token: localStorage.getItem('saas_token'),
  user: JSON.parse(localStorage.getItem('saas_user') || 'null'),
  tenant: JSON.parse(localStorage.getItem('saas_tenant') || 'null'),

  setAuth: (token, user, tenant) => {
    localStorage.setItem('saas_token', token);
    localStorage.setItem('saas_user', JSON.stringify(user));
    if (tenant) {
      localStorage.setItem('saas_tenant', JSON.stringify(tenant));
    }
    set({ token, user, tenant: tenant || null });
  },

  setTenant: (tenant) => {
    localStorage.setItem('saas_tenant', JSON.stringify(tenant));
    set({ tenant });
  },

  logout: () => {
    localStorage.removeItem('saas_token');
    localStorage.removeItem('saas_user');
    localStorage.removeItem('saas_tenant');
    set({ token: null, user: null, tenant: null });
  },
}));

