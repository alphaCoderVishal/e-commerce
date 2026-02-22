# Architecture Diagram (Modular Monolith First)

```mermaid
flowchart LR
    U[Client App] -->|REST + JWT| API[Spring Boot App Service]

    subgraph APP[Modular Monolith]
      AUTH[Auth Module]
      CAT[Catalog Module]
      CART[Cart Module]
      CHK[Checkout Module]
      ORD[Orders Module]
      PAY[Payments Module]
      INV[Inventory Module]
      OBS[Observability + Security]
    end

    API --> AUTH
    API --> CAT
    API --> CART
    API --> CHK
    API --> ORD
    API --> PAY
    API --> INV
    API --> OBS

    CHK --> INV
    CHK --> ORD
    CHK --> PAY
    PAY --> ORD
    PAY --> INV

    CAT --> MONGO[(MongoDB\nCatalog + Variants)]
    ORD --> PG[(PostgreSQL\nOrders)]
    PAY --> PG
    INV --> PG
    CART --> REDIS[(Redis\nCart + Cache + RateLimit)]

    PAY -->|Webhooks| API

    classDef db fill:#f6f9fc,stroke:#2c3e50,color:#2c3e50;
    class MONGO,PG,REDIS db;
```

## Data Ownership

- Catalog module owns product/variant definitions in MongoDB.
- Inventory module owns stock state + reservations in PostgreSQL.
- Orders module owns order aggregates in PostgreSQL.
- Payments module owns payment transactions + webhook dedupe state in PostgreSQL.
- Cart module owns ephemeral cart state in Redis.

## Consistency Strategy

- Strong consistency (ACID) for order + inventory reservation + payment transaction records (PostgreSQL transaction).
- Eventual consistency for provider callback completion through webhook updates.

## API Standards

- OpenAPI-first docs published via `springdoc`.
- JWT bearer auth for protected routes.
- Pagination for list endpoints (`page`, `size`).
- Filtering: catalog search/category filters.
- Idempotency:
  - Checkout: `Idempotency-Key` header
  - Webhooks: `X-Event-Id` header
