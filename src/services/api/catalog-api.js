const LOGIN_TO_REVIEW = 'Inicia sesión para dejar una reseña';
const OBJECT_URL_LIFETIME_MS = 60_000;
// The API calls a transfer awaiting payment PENDIENTE_PAGO; the views know it as PENDIENTE.
const STATUS_NAMES = { PAGADO: 'PAGADO', PENDIENTE_PAGO: 'PENDIENTE' };

export function createApiCatalogService({ api }) {
  return {
    listProducts: (criteria = {}) => api.get('/api/productos', criteria),
    getProduct: id => api.get(`/api/productos/${Number(id)}`),
    listCategories: () => api.get('/api/categorias'),
    listBrands: () => api.get('/api/marcas'),
  };
}

export function createApiReviewService({ api, services }) {
  return {
    listReviews: idProducto => api.get(`/api/productos/${Number(idProducto)}/resenas`),
    async canReview(idProducto) {
      if (!(await services.auth.currentUser())) return { puede: false, motivo: LOGIN_TO_REVIEW };
      return api.get(`/api/productos/${Number(idProducto)}/resenas/permiso`);
    },
    addReview: (idProducto, data) => api.post(`/api/productos/${Number(idProducto)}/resenas`, {
      calificacion: Number(data?.calificacion), comentario: data?.comentario,
    }),
  };
}

export function createApiDownloadService({ api, services }) {
  async function purchaseStatus(idProducto) {
    if (!(await services.auth.currentUser())) return null;
    const { estado } = await api.get(`/api/productos/${Number(idProducto)}/acceso`);
    return STATUS_NAMES[estado] ?? null;
  }

  // Sold files are not public: they are fetched with the session token and handed to the
  // browser as a short-lived object URL.
  async function registerDownload(idDetalle) {
    const { nombreArchivo, contenido } = await api.download(`/api/descargas/${Number(idDetalle)}/archivo`);
    const url = URL.createObjectURL(contenido);
    setTimeout(() => URL.revokeObjectURL(url), OBJECT_URL_LIFETIME_MS);
    return { url, nombreArchivo };
  }

  return {
    listMyDownloads: () => api.get('/api/descargas'),
    registerDownload,
    purchaseStatus,
    hasAccess: async idProducto => (await purchaseStatus(idProducto)) === 'PAGADO',
  };
}
