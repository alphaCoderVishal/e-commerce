import http from './http';

export const authApi = {
  register: (payload) => http.post('/api/v1/auth/register', payload).then((res) => res.data),
  login: (payload) => http.post('/api/v1/auth/login', payload).then((res) => res.data),
  me: () => http.get('/api/v1/auth/me').then((res) => res.data)
};

export const catalogApi = {
  list: (params) => http.get('/api/v1/catalog/products', { params }).then((res) => res.data),
  create: (payload) => http.post('/api/v1/catalog/products', payload).then((res) => res.data),
  update: (productId, payload) => http.put(`/api/v1/catalog/products/${productId}`, payload).then((res) => res.data),
  deactivate: (productId) => http.delete(`/api/v1/catalog/products/${productId}`).then((res) => res.data)
};

export const cartApi = {
  get: () => http.get('/api/v1/cart').then((res) => res.data),
  addItem: (payload) => http.post('/api/v1/cart/items', payload).then((res) => res.data),
  updateItem: (variantId, payload) => http.put(`/api/v1/cart/items/${variantId}`, payload).then((res) => res.data),
  removeItem: (variantId) => http.delete(`/api/v1/cart/items/${variantId}`).then((res) => res.data),
  clear: () => http.delete('/api/v1/cart/clear').then((res) => res.data)
};

export const checkoutApi = {
  checkout: (payload, idempotencyKey) =>
    http
      .post('/api/v1/checkout', payload, {
        headers: idempotencyKey ? { 'Idempotency-Key': idempotencyKey } : {}
      })
      .then((res) => res.data)
};

export const ordersApi = {
  list: (params) => http.get('/api/v1/orders', { params }).then((res) => res.data),
  getById: (orderId) => http.get(`/api/v1/orders/${orderId}`).then((res) => res.data)
};

export const paymentsApi = {
  getOrderPayment: (orderId) => http.get(`/api/v1/payments/orders/${orderId}`).then((res) => res.data),
  sendWebhook: (provider, eventId, payload) =>
    http
      .post(`/api/v1/payments/webhooks/${provider}`, payload, {
        headers: {
          'X-Event-Id': eventId
        }
      })
      .then((res) => res.data)
};

export const inventoryApi = {
  get: (variantId) => http.get(`/api/v1/inventory/variants/${variantId}`).then((res) => res.data),
  adjust: (payload) => http.post('/api/v1/inventory/adjust', payload).then((res) => res.data)
};
