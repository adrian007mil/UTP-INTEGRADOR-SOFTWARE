import { createMemoryStorage } from '../../src/infra/storage.js';

/**
 * fetch falso para probar la capa API sin servidor. Cada ruta "MÉTODO /path" responde con
 * { status, body, headers } o con una función que recibe la petición. Guarda todo lo que se pidió.
 */
export function createFakeFetch(routes) {
  const calls = [];
  async function fetchFn(url, options = {}) {
    const path = url.split('?')[0];
    const method = options.method ?? 'GET';
    const call = { method, url, path, headers: options.headers ?? {}, body: options.body ? JSON.parse(options.body) : undefined };
    calls.push(call);
    const route = routes[`${method} ${path}`];
    if (!route) return response({ status: 404, body: { error: 'NotFoundError', mensaje: `Sin ruta falsa para ${method} ${path}` } });
    return response(typeof route === 'function' ? route(call) : route);
  }
  return { fetchFn, calls };
}

function response({ status = 200, body = null, headers = {}, blob = null }) {
  return {
    status,
    ok: status >= 200 && status < 300,
    headers: { get: name => headers[name] ?? null },
    json: async () => (body === null ? Promise.reject(new Error('sin cuerpo')) : body),
    blob: async () => blob,
  };
}

export const memoryStorage = createMemoryStorage;
