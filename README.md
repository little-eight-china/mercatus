# Mercatus

DDD-style e-commerce MVP. Currently implements **OrderContext** with an in-memory Product catalog ACL.

## Stack

Java 21 · Spring Boot 3.4 · JPA · H2 · Gradle 8.12

## Prerequisites

```bash
# macOS
brew install openjdk@21
export PATH="/opt/homebrew/opt/openjdk@21/bin:$PATH"
```

## Scripts

| Script | Purpose |
|--------|---------|
| `./scripts/build.sh` | Clean build (add `--with-tests` to run tests) |
| `./scripts/test.sh` | Run tests |
| `./scripts/run.sh` | Start in foreground (Ctrl+C to stop) |
| `./scripts/start.sh` | Start in background |
| `./scripts/stop.sh` | Stop background process |
| `./scripts/smoke.sh` | API smoke: create → pay → ship → deliver |
| `./scripts/clean.sh` | Clean build + runtime files |

```bash
./scripts/build.sh
./scripts/start.sh
./scripts/smoke.sh
./scripts/stop.sh
```

Or foreground:

```bash
./scripts/run.sh
```

Or via Gradle Wrapper directly:

```bash
./gradlew bootRun
./gradlew test
./gradlew build
```

API base: `http://localhost:8080/api/orders` · H2 console: `/h2-console`

### Create order

Price/name come from the catalog — clients only send `productId` + `quantity`:

```json
POST /api/orders
{
  "userId": "user-001",
  "province": "广东省",
  "city": "深圳市",
  "district": "南山区",
  "detail": "科技园路1号",
  "postalCode": "518000",
  "items": [
    { "productId": "product-001", "quantity": 1 },
    { "productId": "product-002", "quantity": 1 }
  ]
}
```

Seeded catalog IDs: `product-001` … `product-007` (see `InMemoryProductCatalog`).

### Lifecycle

`PUT /api/orders/{id}/pay|ship|deliver|cancel` · `GET /api/orders/{id}`

## Architecture notes

See `docs/ddd-architecture.md`. Key runtime guarantees in this MVP:

- Authoritative price/stock via `ProductCatalog` port
- Order persist + stock deduct in one TX; in-memory stock compensated on rollback
- Domain events handled `@TransactionalEventListener(AFTER_COMMIT)`
- Optimistic locking on `OrderPO.version`
