# Resume Commerce Backend (Java + Spring Boot)

Modular monolith e-commerce backend designed for MVP-first delivery and microservice extraction later.

## Stack

- Java 21, Spring Boot 3
- REST APIs + OpenAPI (`/swagger-ui.html`)
- PostgreSQL: orders, payments, inventory (ACID/transactions)
- MongoDB: catalog + variants
- Redis: cart/session state, cache-aside catalog cache, rate limiting counters
- Azure App Service (initial deployment)
- GitHub Actions (CI/CD)

## Domain Modules

- `auth`: registration/login/JWT
- `catalog`: product + variant management (MongoDB)
- `cart`: Redis-backed cart
- `inventory`: stock + reservation/commit/release
- `checkout`: idempotent order creation and payment initialization
- `orders`: user order history
- `payments`: payment transactions + idempotent webhook handling
- `common`: security, exception handling, observability, cache config, demo data seeding

## Key Capabilities

- JWT auth and RBAC (`USER`, `ADMIN`)
- Catalog with variant-level pricing
- Cart CRUD backed by Redis
- Checkout with `Idempotency-Key` support
- ACID order + inventory reservation flow in PostgreSQL transaction
- Payment webhooks with idempotency (`X-Event-Id` + processed event store)
- Inventory reservation lifecycle:
  - Reserve on checkout
  - Commit on payment success
  - Release on payment failure or reservation expiry
- Cache-aside for catalog list/detail with cache invalidation on writes
- Pagination and filtering for catalog + orders
- Structured logs + Actuator + Prometheus metrics
- Request rate limiting via Redis

## Local Run

### 1. Start infrastructure

```bash
docker compose up -d
```

### 2. Run app

```bash
mvn spring-boot:run
```

If you use environment variables:

```bash
export DB_URL=jdbc:postgresql://localhost:5432/ecommerce
export DB_USER=postgres
export DB_PASSWORD=postgres
export MONGO_URI=mongodb://localhost:27017/ecommerce_catalog
export REDIS_HOST=localhost
export REDIS_PORT=6379
export JWT_SECRET='replace-with-strong-32-byte-min-secret'
```

## Seeded Demo Accounts

- Admin: `admin@demo.com` / `Admin@12345`
- User: `user@demo.com` / `User@12345`

## API Summary

- Auth: `/api/v1/auth/register`, `/api/v1/auth/login`, `/api/v1/auth/me`
- Catalog: `/api/v1/catalog/products` (+ admin CRUD)
- Cart: `/api/v1/cart`
- Inventory: `/api/v1/inventory` (admin adjust)
- Checkout: `/api/v1/checkout` (`Idempotency-Key` optional header)
- Orders: `/api/v1/orders`
- Payments webhooks: `/api/v1/payments/webhooks/{stripe|razorpay}` with `X-Event-Id`

## Checkout + Payment Flow

1. User adds variant items to cart.
2. `POST /api/v1/checkout` creates order + reserves stock.
3. Payment transaction is created and linked with order.
4. Provider webhook marks payment `SUCCESS` or `FAILED`.
5. System commits or releases reservations accordingly.

## Webhook Idempotency Contract

Headers/body required:

- `X-Event-Id`: unique provider event id
- Body: `providerPaymentId` or `orderId`, `status`

The system stores processed events in `processed_webhook` table to ignore duplicates safely.

## Observability

- Health: `/actuator/health`
- Metrics: `/actuator/metrics`
- Prometheus scrape: `/actuator/prometheus`
- Logs include trace/span/request IDs for request correlation.

## CI/CD

- CI: `.github/workflows/ci.yml`
  - build + test on PR and push
- CD: `.github/workflows/cd-azure-appservice.yml`
  - deploy JAR to Azure App Service from `main`

## Branching + PR Workflow

Recommended:

- Feature branch naming: `feature/<scope>-<ticket>`
- PR to `main` with at least 1 reviewer
- Required checks: CI build, tests, code scan
- No direct pushes to `main`

Detailed policy: `docs/branch-protection.md`

## Scale-Out Readiness

Extraction candidates:

- `payments` module to standalone service first
- `orders` module next (with order lifecycle/event stream)
- Introduce Kafka + outbox pattern for reliable integration events
- Move to AKS when traffic/team complexity justifies orchestration

See: `docs/architecture.md` and `docs/scale-out-plan.md`
