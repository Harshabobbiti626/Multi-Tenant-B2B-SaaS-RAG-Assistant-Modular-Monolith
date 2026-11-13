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

const getStorageItem = (key: string): string | null => {
  if (typeof window !== 'undefined' && window.localStorage) {
    try {
      return window.localStorage.getItem(key);
    } catch {
      return null;
    }
  }
  return null;
};

const setStorageItem = (key: string, value: string): void => {
  if (typeof window !== 'undefined' && window.localStorage) {
    try {
      window.localStorage.setItem(key, value);
    } catch {}
  }
};

const removeStorageItem = (key: string): void => {
  if (typeof window !== 'undefined' && window.localStorage) {
    try {
      window.localStorage.removeItem(key);
    } catch {}
  }
};

export const useAuthStore = create<AuthState>((set) => ({
  token: getStorageItem('saas_token'),
  user: JSON.parse(getStorageItem('saas_user') || 'null'),
  tenant: JSON.parse(getStorageItem('saas_tenant') || 'null'),

  setAuth: (token, user, tenant) => {
    setStorageItem('saas_token', token);
    setStorageItem('saas_user', JSON.stringify(user));
    if (tenant) {
      setStorageItem('saas_tenant', JSON.stringify(tenant));
    }
    set({ token, user, tenant: tenant || null });
  },

  setTenant: (tenant) => {
    setStorageItem('saas_tenant', JSON.stringify(tenant));
    set({ tenant });
  },

  logout: () => {
    removeStorageItem('saas_token');
    removeStorageItem('saas_user');
    removeStorageItem('saas_tenant');
    set({ token: null, user: null, tenant: null });
  },
}));

