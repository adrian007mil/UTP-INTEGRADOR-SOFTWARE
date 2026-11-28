import { AuthError, ForbiddenError } from '../../core/errors.js';

const UNKNOWN = Symbol('unknown');

// Same interface as createAuthService, backed by /api/auth. The current user is cached because every
// render asks for it; it is refreshed on login, logout and profile changes.
export function createApiAuthService({ api }) {
  const listeners = new Set();
  let cached = UNKNOWN;

  async function setUser(user) {
    cached = user;
    for (const listener of listeners) await listener(user);
    return user;
  }

  async function startSession(response) {
    api.token.set(response.token);
    return setUser(response.usuario);
  }

  async function currentUser() {
    if (cached !== UNKNOWN) return cached;
    if (!api.token.get()) return (cached = null);
    try {
      cached = await api.get('/api/auth/sesion');
    } catch (error) {
      if (!(error instanceof AuthError)) throw error;
      cached = null;
    }
    return cached;
  }

  async function requireUser() {
    const user = await currentUser();
    if (!user) throw new AuthError('Inicia sesión para continuar');
    return user;
  }

  async function requireAdmin() {
    const user = await requireUser();
    if (user.rol !== 'ADMIN') throw new ForbiddenError('Esta acción es solo para administradores');
    return user;
  }

  async function logout() {
    try {
      await api.post('/api/auth/logout');
    } finally {
      api.token.set(null);
      await setUser(null);
    }
  }

  return {
    register: async data => startSession(await api.post('/api/auth/registro', data)),
    login: async (identificador, contrasena) => startSession(await api.post('/api/auth/login', { identificador, contrasena })),
    logout,
    currentUser,
    requireUser,
    requireAdmin,
    setUser,
    onSessionChange(listener) {
      listeners.add(listener);
      return () => listeners.delete(listener);
    },
  };
}

export function createApiPasswordResetService({ api }) {
  return {
    // The link travels only by email; the server never returns it, unlike the offline demo.
    request: async email => {
      await api.post('/api/auth/recuperar', { email });
      return { enlaceDemo: null };
    },
    isValid: async token => (await api.get(`/api/auth/recuperar/${encodeURIComponent(token)}`)).valido,
    reset: (token, contrasena, confirmacion) => api.post('/api/auth/restablecer', { token, contrasena, confirmacion }),
  };
}

export function createApiProfileService({ api, services }) {
  return {
    updateProfile: async data => services.auth.setUser(await api.put('/api/perfil', data)),
    changePassword: (actual, contrasena, confirmacion) => api.post('/api/perfil/contrasena', { actual, contrasena, confirmacion }),
  };
}
