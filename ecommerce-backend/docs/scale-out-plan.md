# Scale-Out Plan (Phase 2+)

## Extraction Order

1. Payments service extraction
2. Orders service extraction
3. Inventory service extraction
4. Catalog read model and search indexing improvements

## Eventing

- Introduce Kafka topics:
  - `order.created`
  - `payment.succeeded`
  - `payment.failed`
  - `inventory.reserved`
  - `inventory.released`
- Use transactional outbox in PostgreSQL for reliable event publication.

## Platform Evolution

- Move from Azure App Service to AKS when either:
  - sustained high throughput requires independent scaling, or
  - team owns 3+ independently deployable services.
- Add API Gateway + service mesh only after clear operational need.

## Reliability

- Add dead-letter queues for failed consumer processing.
- Add idempotent consumers keyed by event id.
- Define SLOs and alerts per service before extraction.
