import {
  AppError, AuthError, ConflictError, ForbiddenError, NotFoundError, PaymentDeclinedError, ValidationError,
} from '../core/errors.js';

export const TOKEN_KEY = 'omnimelody:api:token';
const NO_CONTENT = 204;
const UNAUTHORIZED = 401;
const NETWORK_MESSAGE = 'No pudimos conectar con el servidor. Revisa tu conexión e inténtalo de nuevo.';

// The backend sends the same error names the views already handle, so each one maps back to its class.
const ERROR_TYPES = {
  ValidationError: body => new ValidationError(body.mensaje, body.campos ?? {}),
  PaymentDeclinedError: body => new PaymentDeclinedError(body.mensaje, body.campos?.motivo),
  NotFoundError: body => new NotFoundError(body.mensaje),
  AuthError: body => new AuthError(body.mensaje),
  ForbiddenError: body => new ForbiddenError(body.mensaje),
  ConflictError: body => new ConflictError(body.mensaje),
};

function toError(body, status) {
  const build = ERROR_TYPES[body?.error];
  if (build) return build(body);
  return new AppError(body?.mensaje ?? `Error inesperado del servidor (${status})`, 'ServerError');
}

function queryString(params = {}) {
  const entries = Object.entries(params).filter(([, value]) => value !== undefined && value !== null && value !== '');
  return entries.length ? `?${new URLSearchParams(entries)}` : '';
}

export function createApiClient({ baseUrl = '', storage, fetchFn = globalThis.fetch.bind(globalThis) }) {
  const token = {
    get: () => storage.getItem(TOKEN_KEY),
    set: value => (value ? storage.setItem(TOKEN_KEY, value) : storage.removeItem(TOKEN_KEY)),
  };

  async function send(method, path, { body, query, accept = 'application/json' } = {}) {
    const headers = { Accept: accept };
    if (body !== undefined) headers['Content-Type'] = 'application/json';
    const current = token.get();
    if (current) headers.Authorization = `Bearer ${current}`;
    let response;
    try {
      response = await fetchFn(`${baseUrl}${path}${queryString(query)}`, { method, headers, body: body === undefined ? undefined : JSON.stringify(body) });
    } catch {
      throw new AppError(NETWORK_MESSAGE, 'NetworkError');
    }
    if (response.status === UNAUTHORIZED) token.set(null);
    return response;
  }

  async function request(method, path, options) {
    const response = await send(method, path, options);
    if (response.status === NO_CONTENT) return null;
    const body = await response.json().catch(() => null);
    if (!response.ok) throw toError(body, response.status);
    return body;
  }

  /** For protected files (PDF, Excel): returns the blob plus the name the server suggests. */
  async function download(path, query) {
    const response = await send('GET', path, { query, accept: '*/*' });
    if (!response.ok) throw toError(await response.json().catch(() => null), response.status);
    const disposition = response.headers.get('Content-Disposition') ?? '';
    const nombreArchivo = /filename="?([^";]+)"?/.exec(disposition)?.[1] ?? 'archivo';
    return { nombreArchivo, contenido: await response.blob() };
  }

  return {
    token,
    download,
    get: (path, query) => request('GET', path, { query }),
    post: (path, body) => request('POST', path, { body: body ?? {} }),
    put: (path, body) => request('PUT', path, { body: body ?? {} }),
    del: path => request('DELETE', path),
  };
}
