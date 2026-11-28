import { test } from 'node:test';
import assert from 'node:assert/strict';
import { createApiClient, TOKEN_KEY } from '../../src/infra/api-client.js';
import { AppError, AuthError, ConflictError, PaymentDeclinedError, ValidationError } from '../../src/core/errors.js';
import { createFakeFetch, memoryStorage } from '../helpers/fake-api.js';

const client = (routes, storage = memoryStorage()) => {
  const fake = createFakeFetch(routes);
  return { api: createApiClient({ storage, fetchFn: fake.fetchFn }), calls: fake.calls, storage };
};

test('envía el token guardado como Bearer y omite los parámetros vacíos', async () => {
  const storage = memoryStorage();
  storage.setItem(TOKEN_KEY, 'abc');
  const { api, calls } = client({ 'GET /api/productos': { body: [] } }, storage);

  await api.get('/api/productos', { texto: 'yamaha', idMarca: '', orden: null });

  assert.equal(calls[0].headers.Authorization, 'Bearer abc');
  assert.equal(calls[0].url, '/api/productos?texto=yamaha');
});

test('los errores de la API vuelven como las mismas clases que usan las vistas', async () => {
  const { api } = client({
    'POST /api/auth/registro': { status: 400, body: { error: 'ValidationError', mensaje: 'Revisa', campos: { dni: 'El DNI debe tener 8 dígitos' } } },
    'POST /api/pedidos': { status: 402, body: { error: 'PaymentDeclinedError', mensaje: 'El pago fue rechazado', campos: { motivo: 'Fondos insuficientes' } } },
    'POST /api/carrito/items': { status: 409, body: { error: 'ConflictError', mensaje: 'Solo quedan 2 unidades' } },
    'GET /api/admin/dashboard': { status: 500, body: { error: 'ServerError', mensaje: 'Ocurrió un error inesperado' } },
  });

  await assert.rejects(api.post('/api/auth/registro', {}), e => e instanceof ValidationError && e.fields.dni === 'El DNI debe tener 8 dígitos');
  await assert.rejects(api.post('/api/pedidos', {}), e => e instanceof PaymentDeclinedError && e.reason === 'Fondos insuficientes');
  await assert.rejects(api.post('/api/carrito/items', {}), e => e instanceof ConflictError && e.message === 'Solo quedan 2 unidades');
  await assert.rejects(api.get('/api/admin/dashboard'), e => e instanceof AppError && e.code === 'ServerError');
});

test('un 401 borra el token vencido', async () => {
  const storage = memoryStorage();
  storage.setItem(TOKEN_KEY, 'vencido');
  const { api } = client({ 'GET /api/auth/sesion': { status: 401, body: { error: 'AuthError', mensaje: 'Tu sesión expiró' } } }, storage);

  await assert.rejects(api.get('/api/auth/sesion'), AuthError);
  assert.equal(storage.getItem(TOKEN_KEY), null);
});

test('sin conexión lanza un error entendible', async () => {
  const api = createApiClient({ storage: memoryStorage(), fetchFn: async () => { throw new TypeError('Failed to fetch'); } });

  await assert.rejects(api.get('/api/productos'), e => e.code === 'NetworkError' && /conectar con el servidor/.test(e.message));
});

test('204 devuelve null y las descargas traen el nombre sugerido por el servidor', async () => {
  const blob = { size: 10 };
  const { api } = client({
    'DELETE /api/direcciones/3': { status: 204 },
    'GET /api/descargas/7/archivo': { blob, headers: { 'Content-Disposition': 'attachment; filename="guia.pdf"' } },
  });

  assert.equal(await api.del('/api/direcciones/3'), null);
  assert.deepEqual(await api.download('/api/descargas/7/archivo'), { nombreArchivo: 'guia.pdf', contenido: blob });
});
