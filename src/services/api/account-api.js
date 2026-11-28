import { NotFoundError } from '../../core/errors.js';

export function createApiAddressService({ api }) {
  return {
    list: () => api.get('/api/direcciones'),
    async get(id) {
      const address = (await api.get('/api/direcciones')).find(d => d.id === Number(id));
      if (!address) throw new NotFoundError('No encontramos esa dirección');
      return address;
    },
    add: data => api.post('/api/direcciones', data),
    update: (id, data) => api.put(`/api/direcciones/${Number(id)}`, data),
    setDefault: id => api.post(`/api/direcciones/${Number(id)}/predeterminada`),
    remove: id => api.del(`/api/direcciones/${Number(id)}`),
  };
}

export function createApiMailboxService({ api, services }) {
  return {
    list: () => api.get('/api/buzon'),
    async unreadCount() {
      if (!(await services.auth.currentUser())) return 0;
      return (await api.get('/api/buzon/no-leidos')).total;
    },
    markRead: id => api.post(`/api/buzon/${Number(id)}/leido`),
  };
}

export function createApiCheckoutService({ api }) {
  return {
    placeOrder: ({ idDireccion, metodoPago, detallesPago, comprobante, totalEsperado } = {}) =>
      api.post('/api/pedidos', { idDireccion, metodoPago, detallesPago, comprobante, totalEsperado }),
  };
}

export function createApiOrderService({ api }) {
  return {
    listMyOrders: () => api.get('/api/pedidos'),
    getMyOrder: id => api.get(`/api/pedidos/${Number(id)}`),
    getReceipt: id => api.get(`/api/comprobantes/${Number(id)}`),
    listAllOrders: (filters = {}) => api.get('/api/admin/pedidos', { estado: filters.estado, texto: filters.texto }),
    confirmTransfer: id => api.post(`/api/admin/pedidos/${Number(id)}/confirmar-transferencia`),
    advanceShipment: id => api.post(`/api/admin/pedidos/${Number(id)}/avanzar-envio`),
  };
}
