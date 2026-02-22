# Resume Commerce Frontend (React + Vite)

Frontend UI for the Spring Boot backend in `../ecommerce-backend`.

## Features

- JWT auth (login/register/me)
- Catalog browsing with search/category filters and pagination
- Variant-based add-to-cart
- Cart management (update quantity, remove, clear)
- Checkout with `Idempotency-Key`
- Orders list + order details + payment transaction view
- Webhook simulation buttons for payment demo flows
- Admin console:
  - Create product + variant
  - Adjust inventory by variant ID

## Backend Compatibility

This UI is wired to these backend APIs:

- `/api/v1/auth/*`
- `/api/v1/catalog/products`
- `/api/v1/cart/*`
- `/api/v1/checkout`
- `/api/v1/orders/*`
- `/api/v1/payments/orders/{orderId}`
- `/api/v1/payments/webhooks/{provider}`
- `/api/v1/inventory/*`

## Run

1. Start backend dependencies and backend app first.
2. In this folder install dependencies:

```bash
npm install
```

3. Start frontend:

```bash
npm run dev
```

4. Open `http://localhost:5173`.

## Environment

Create `.env` if your backend is not on `http://localhost:8080`:

```bash
VITE_API_BASE_URL=http://localhost:8080
```

## Demo Accounts (from backend seeder)

- `admin@demo.com` / `Admin@12345`
- `user@demo.com` / `User@12345`
