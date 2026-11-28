import { addItem, setQuantity as setItemQuantity, removeItem } from '../../core/cart-rules.js';
import { computeTotals, lineTotal } from '../../core/totals.js';
import { shippingCost, hasPhysical } from '../../core/shipping.js';

export const GUEST_CART_KEY = 'omnimelody:api:carrito-invitado';

function guestProblem(producto, cantidad) {
  if (producto.tipoProducto !== 'FISICO') return null;
  if (producto.stock === 0) return 'Agotado';
  return cantidad > producto.stock ? `Solo quedan ${producto.stock} unidades` : null;
}

// Signed-in customers use the server cart (/api/carrito). A guest's cart stays in the browser with the
// same pure rules, and is merged into the server cart as soon as the guest signs in.
export function createApiCartService({ api, services, storage }) {
  const guest = {
    items: () => JSON.parse(storage.getItem(GUEST_CART_KEY) ?? '[]'),
    save: items => storage.setItem(GUEST_CART_KEY, JSON.stringify(items)),
  };

  async function guestCart() {
    const products = await services.catalog.listProducts({});
    const lines = guest.items().map(item => ({ item, producto: products.find(p => p.id === item.idProducto) }))
      .filter(({ producto }) => producto)
      .map(({ item, producto }) => ({
        producto, cantidad: item.cantidad, precioUnitario: producto.precio,
        subtotalLinea: lineTotal(producto.precio, item.cantidad), problema: guestProblem(producto, item.cantidad),
      }));
    return { lines, tieneFisicos: lines.some(l => l.producto.tipoProducto === 'FISICO'), cantidadTotal: lines.reduce((n, l) => n + l.cantidad, 0) };
  }

  async function changeGuest(change) {
    guest.save(await change(guest.items()));
    return guestCart();
  }

  const signedIn = async () => Boolean(await services.auth.currentUser());

  async function getCart() {
    return (await signedIn()) ? api.get('/api/carrito') : guestCart();
  }

  async function add(idProducto, cantidad = 1) {
    if (await signedIn()) return api.post('/api/carrito/items', { idProducto: Number(idProducto), cantidad: Number(cantidad) });
    const producto = await services.catalog.getProduct(idProducto);
    return changeGuest(items => addItem(items, producto, producto.stock, cantidad));
  }

  async function setQuantity(idProducto, cantidad) {
    if (await signedIn()) return api.put(`/api/carrito/items/${Number(idProducto)}`, { cantidad: Number(cantidad) });
    const producto = await services.catalog.getProduct(idProducto);
    return changeGuest(items => setItemQuantity(items, producto, producto.stock, cantidad));
  }

  async function remove(idProducto) {
    if (await signedIn()) return api.del(`/api/carrito/items/${Number(idProducto)}`);
    return changeGuest(items => removeItem(items, idProducto));
  }

  async function clear() {
    if (await signedIn()) return api.del('/api/carrito');
    return changeGuest(() => []);
  }

  async function previewTotals(departamento) {
    if (await signedIn()) return api.get('/api/carrito/totales', { departamento });
    const priced = (await guestCart()).lines.map(l => ({ precioUnitario: l.precioUnitario, cantidad: l.cantidad, tipoProducto: l.producto.tipoProducto }));
    if (departamento || !hasPhysical(priced)) return computeTotals(priced, shippingCost(priced, departamento));
    return { ...computeTotals(priced, 0), costoEnvio: null };
  }

  async function mergeGuestCart() {
    const items = guest.items();
    if (items.length === 0) return;
    await api.post('/api/carrito/fusionar', { items });
    guest.save([]);
  }

  services.auth.onSessionChange(async user => { if (user) await mergeGuestCart(); });

  return { getCart, add, setQuantity, remove, clear, previewTotals, totals: previewTotals, mergeGuestCart };
}
