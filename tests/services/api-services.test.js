import { test } from 'node:test';
import assert from 'node:assert/strict';
import { createApiContainer } from '../../src/services/api/api-container.js';
import { GUEST_CART_KEY } from '../../src/services/api/cart-api.js';
import { TOKEN_KEY } from '../../src/infra/api-client.js';
import { AuthError } from '../../src/core/errors.js';
import { createFakeFetch, memoryStorage } from '../helpers/fake-api.js';

const USER = { id: 2, rol: 'CLIENTE', nombres: 'Lucía', usuario: 'cliente.demo' };
const FLAUTA = { id: 8, nombre: 'Flauta', precio: 79, tipoProducto: 'FISICO', stock: 14, estado: 'A' };

function container(routes, storage = memoryStorage()) {
  const fake = createFakeFetch(routes);
  return { ...createApiContainer({ storage, fetchFn: fake.fetchFn }), calls: fake.calls, storage };
}

test('el login guarda el token y la sesión se consulta una sola vez', async () => {
  const { services, calls, storage } = container({
    'POST /api/auth/login': { body: { token: 'tok', usuario: USER } },
    'POST /api/carrito/fusionar': { body: {} },
  });

  assert.equal(await services.auth.currentUser(), null);
  await services.auth.login('cliente.demo', 'Demo2026!');

  assert.equal(storage.getItem(TOKEN_KEY), 'tok');
  assert.deepEqual(await services.auth.currentUser(), USER);
  assert.equal(calls.filter(c => c.path === '/api/auth/sesion').length, 0);
});

test('un token rechazado deja al visitante sin sesión en lugar de romper la página', async () => {
  const storage = memoryStorage();
  storage.setItem(TOKEN_KEY, 'viejo');
  const { services } = container({ 'GET /api/auth/sesion': { status: 401, body: { error: 'AuthError', mensaje: 'expiró' } } }, storage);

  assert.equal(await services.auth.currentUser(), null);
  await assert.rejects(services.auth.requireUser(), AuthError);
});

test('el carrito de invitado vive en el navegador y se fusiona al iniciar sesión', async () => {
  const { services, calls, storage } = container({
    'GET /api/productos': { body: [FLAUTA] },
    'GET /api/productos/8': { body: FLAUTA },
    'POST /api/auth/login': { body: { token: 'tok', usuario: USER } },
    'POST /api/carrito/fusionar': { body: { lines: [] } },
  });

  const cart = await services.cart.add(8, 2);
  assert.equal(cart.cantidadTotal, 2);
  assert.equal(cart.lines[0].subtotalLinea, 158);

  await services.auth.login('cliente.demo', 'Demo2026!');

  const merge = calls.find(c => c.path === '/api/carrito/fusionar');
  assert.deepEqual(merge.body, { items: [{ idProducto: 8, cantidad: 2 }] });
  assert.equal(storage.getItem(GUEST_CART_KEY), '[]');
});

test('los totales del invitado dejan el envío pendiente hasta elegir destino', async () => {
  const { services } = container({ 'GET /api/productos': { body: [FLAUTA] }, 'GET /api/productos/8': { body: FLAUTA } });
  await services.cart.add(8, 1);

  assert.equal((await services.cart.previewTotals()).costoEnvio, null);
  assert.equal((await services.cart.previewTotals('Cusco')).total, 104);
});

test('las categorías y alertas del panel llegan con el formato de las vistas', async () => {
  const { services } = container({
    'GET /api/admin/categorias': { body: [{ categoria: { id: 1, nombre: 'Cuerdas' }, totalProductos: 0, hijas: [{ categoria: { id: 2, nombre: 'Guitarras' }, totalProductos: 3, hijas: [] }] }] },
    'GET /api/admin/dashboard': { body: { rango: {}, kpis: {}, recientes: [], alertas: [{ id: 5, idProducto: 4, producto: 'Ukelele', stockActual: 0, stockMinimo: 3, fechaAlerta: 'x' }] } },
  });

  const [cuerdas] = await services.adminCategories.list();
  assert.equal(cuerdas.nombre, 'Cuerdas');
  assert.equal(cuerdas.hijas[0].totalProductos, 3);
  const { alertas } = await services.dashboard.getDashboard();
  assert.deepEqual(alertas[0].producto, { id: 4, nombre: 'Ukelele' });
  assert.equal(alertas[0].alerta.stockActual, 0);
});

test('el estado de compra traduce PENDIENTE_PAGO y sin sesión no consulta', async () => {
  const storage = memoryStorage();
  storage.setItem(TOKEN_KEY, 'tok');
  const { services } = container({
    'GET /api/auth/sesion': { body: USER },
    'GET /api/productos/6/acceso': { body: { estado: 'PENDIENTE_PAGO' } },
  }, storage);

  assert.equal(await services.downloads.purchaseStatus(6), 'PENDIENTE');
  assert.equal(await services.downloads.hasAccess(6), false);
  const guest = container({});
  assert.equal(await guest.services.downloads.purchaseStatus(6), null);
  assert.deepEqual(await guest.services.reviews.canReview(6), { puede: false, motivo: 'Inicia sesión para dejar una reseña' });
});
