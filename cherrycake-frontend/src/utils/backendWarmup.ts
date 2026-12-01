import { api } from '../api/client';

export const ESTIMATED_COLD_START_SECONDS = 45;

let warmupStartedAt = Date.now();
let backendReady = false;
const listeners = new Set<() => void>();

export function getWarmupStartedAt(): number {
  return warmupStartedAt;
}

export function isBackendReady(): boolean {
  return backendReady;
}

export function markBackendReady(): void {
  if (backendReady) return;
  backendReady = true;
  listeners.forEach((listener) => listener());
}

export function resetWarmupState(): void {
  warmupStartedAt = Date.now();
  backendReady = false;
}

export function subscribeBackendReady(listener: () => void): () => void {
  listeners.add(listener);
  return () => {
    listeners.delete(listener);
  };
}

export async function pingBackendOnce(signal?: AbortSignal): Promise<boolean> {
  try {
    await api.get('/regions', { silent: true, timeout: 65000, signal });
    markBackendReady();
    return true;
  } catch {
    return false;
  }
}
