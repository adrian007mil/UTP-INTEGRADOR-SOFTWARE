// The admin form sends every field as text, like the HTML form it comes from.
const asText = data => Object.fromEntries(Object.entries(data ?? {}).map(([key, value]) => [key, value == null ? value : String(value)]));

// The API nests each category as { categoria, totalProductos, hijas }; the views expect it flattened.
const flattenCategory = node => ({ ...node.categoria, totalProductos: node.totalProductos, hijas: node.hijas.map(flattenCategory) });

const toAlertView = alert => ({
  alerta: { id: alert.id, idProducto: alert.idProducto, stockActual: alert.stockActual, stockMinimo: alert.stockMinimo, fechaAlerta: alert.fechaAlerta },
  producto: { id: alert.idProducto, nombre: alert.producto },
});

export function createApiAdminProductService({ api }) {
  return {
    list: () => api.get('/api/admin/productos'),
    create: data => api.post('/api/admin/productos', asText(data)),
    update: (id, data) => api.put(`/api/admin/productos/${Number(id)}`, asText(data)),
    setActive: (id, activo) => api.put(`/api/admin/productos/${Number(id)}/estado`, { activo: Boolean(activo) }),
    remove: id => api.del(`/api/admin/productos/${Number(id)}`),
  };
}

export function createApiAdminCategoryService({ api }) {
  const body = data => ({
    nombre: data?.nombre, descripcion: data?.descripcion,
    idCategoriaPadre: data?.idCategoriaPadre ? Number(data.idCategoriaPadre) : null,
  });
  return {
    list: async () => (await api.get('/api/admin/categorias')).map(flattenCategory),
    create: data => api.post('/api/admin/categorias', body(data)),
    update: (id, data) => api.put(`/api/admin/categorias/${Number(id)}`, body(data)),
    remove: id => api.del(`/api/admin/categorias/${Number(id)}`),
  };
}

export function createApiDashboardService({ api }) {
  return {
    async getDashboard(rango) {
      const dashboard = await api.get('/api/admin/dashboard', { desde: rango?.desde, hasta: rango?.hasta });
      return { ...dashboard, alertas: dashboard.alertas.map(toAlertView) };
    },
    markAlertAttended: id => api.post(`/api/admin/alertas/${Number(id)}/atendida`),
    // With a server the report is the Excel file built with Apache POI (RF-28), not the offline CSV.
    exportSalesCsv: rango => api.download('/api/admin/reportes/ventas', { desde: rango?.desde, hasta: rango?.hasta }),
  };
}

export function createApiAdminUserService({ api }) {
  return {
    list: (filters = {}) => api.get('/api/admin/usuarios', { texto: filters.texto, rol: filters.rol }),
    setActive: (id, activo) => api.put(`/api/admin/usuarios/${Number(id)}/estado`, { activo: Boolean(activo) }),
  };
}
