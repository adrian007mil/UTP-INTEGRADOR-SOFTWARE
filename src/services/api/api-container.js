import { ConflictError } from '../../core/errors.js';
import { createApiClient } from '../../infra/api-client.js';
import { createStore } from '../../infra/store.js';
import { createCollections } from '../../infra/collection.js';
import { createPreferencesService } from '../preferences-service.js';
import { createApiAuthService, createApiPasswordResetService, createApiProfileService } from './auth-api.js';
import { createApiCatalogService, createApiReviewService, createApiDownloadService } from './catalog-api.js';
import { createApiCartService } from './cart-api.js';
import { createApiAddressService, createApiMailboxService, createApiCheckoutService, createApiOrderService } from './account-api.js';
import {
  createApiAdminProductService, createApiAdminCategoryService, createApiDashboardService, createApiAdminUserService,
} from './admin-api.js';

// Favorites, comparison and course progress are browser conveniences outside the data model,
// so they keep living in local storage even when everything else comes from the server.
const LOCAL_COLLECTIONS = ['preferencias'];

const FACTORIES = {
  auth: createApiAuthService,
  catalog: createApiCatalogService,
  passwordReset: createApiPasswordResetService,
  profile: createApiProfileService,
  reviews: createApiReviewService,
  downloads: createApiDownloadService,
  addresses: createApiAddressService,
  mailbox: createApiMailboxService,
  checkout: createApiCheckoutService,
  orders: createApiOrderService,
  adminProducts: createApiAdminProductService,
  adminCategories: createApiAdminCategoryService,
  dashboard: createApiDashboardService,
  adminUsers: createApiAdminUserService,
};

/** Same `services` shape as createContainer, so the views work unchanged against the backend. */
export function createApiContainer({ storage, apiBase = '', fetchFn }) {
  const api = createApiClient({ baseUrl: apiBase, storage, fetchFn });
  const services = {};
  Object.entries(FACTORIES).forEach(([name, factory]) => { services[name] = factory({ api, services }); });
  services.cart = createApiCartService({ api, services, storage });
  services.preferences = createPreferencesService({ collections: createCollections(createStore(storage), LOCAL_COLLECTIONS), services });
  services.demo = { reset: async () => { throw new ConflictError('Con servidor no hay datos de demo que restablecer'); } };
  return { services, api };
}
