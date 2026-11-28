// runtime-config.json only exists when the backend serves the page (it ships inside the jar).
// On GitHub Pages the request fails and the app runs as the offline demo.
export const RUNTIME_CONFIG_PATH = 'runtime-config.json';

export async function detectRuntime(fetchFn = globalThis.fetch?.bind(globalThis)) {
  if (!fetchFn) return { modo: 'local' };
  try {
    const response = await fetchFn(RUNTIME_CONFIG_PATH, { cache: 'no-store' });
    if (!response.ok) return { modo: 'local' };
    const config = await response.json();
    return config?.modo === 'api' ? { modo: 'api', apiBase: String(config.apiBase ?? '') } : { modo: 'local' };
  } catch {
    return { modo: 'local' };
  }
}
