/**
 * Enterprise API configuration utility.
 * Supports configurable API Base URL for microservice / decoupled production deployments
 * while defaulting to relative paths for local development proxying and Nginx ingress.
 */
export const API_BASE = (import.meta.env.VITE_API_BASE_URL || '').replace(/\/$/, '');

export function apiUrl(path: string): string {
  const cleanPath = path.startsWith('/') ? path : `/${path}`;
  return `${API_BASE}${cleanPath}`;
}

