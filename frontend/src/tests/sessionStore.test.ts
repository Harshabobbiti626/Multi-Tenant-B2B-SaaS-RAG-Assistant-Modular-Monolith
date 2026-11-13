import { describe, it, expect, beforeEach } from 'vitest';
import { useAuthStore } from '../store/useAuthStore';

describe('AuthStore and Tenant Session', () => {
  beforeEach(() => {
    useAuthStore.getState().logout();
  });

  it('should initialize with null session', () => {
    const state = useAuthStore.getState();
    expect(state.token).toBeNull();
    expect(state.user).toBeNull();
    expect(state.tenant).toBeNull();
  });

  it('should persist authenticated user and tenant organization', () => {
    useAuthStore.getState().setAuth(
      'mock.jwt.token',
      {
        id: 'user-1',
        tenantId: 'tenant-1',
        email: 'admin@acme.corp',
        role: 'ROLE_ADMIN',
      },
      {
        id: 'tenant-1',
        slug: 'acme-corp',
        name: 'Acme Corporation',
        tier: 'PRO',
        maxStorageMb: 5000,
        currentStorageBytes: 1024 * 1024 * 50,
      }
    );

    const updated = useAuthStore.getState();
    expect(updated.token).toBe('mock.jwt.token');
    expect(updated.user?.email).toBe('admin@acme.corp');
    expect(updated.tenant?.name).toBe('Acme Corporation');
  });
});

