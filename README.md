# Bank Sharding POC - Spring Boot + PostgreSQL + PgBouncer + Redis

This project demonstrates a bank-style sharded microservice design:

- 4 logical shards across two regions
  - `US_EAST_SHARD_0` -> PgBouncer -> PostgreSQL shard0
  - `US_EAST_SHARD_1` -> PgBouncer -> PostgreSQL shard1
  - `US_WEST_SHARD_0` -> PgBouncer -> PostgreSQL shard2
  - `US_WEST_SHARD_1` -> PgBouncer -> PostgreSQL shard3
- Lookup database for `customerId -> region/shardKey`
- Email lookup for `email -> customerId`
- Spring `AbstractRoutingDataSource`
- ThreadLocal shard routing
- HikariCP small app-side pool
- PgBouncer proxy per shard
- Redis cache for customer reads

## Run infrastructure

```bash
docker compose up -d
```

## Run application

```bash
mvn spring-boot:run
```

## Create a customer

```bash
curl -X POST http://localhost:8080/api/v1/customers \
  -H 'Content-Type: application/json' \
  -d '{
    "customerId": 1001,
    "fullName": "John West",
    "email": "john@example.com",
    "region": "US_WEST",
    "balance": 1500.00
  }'
```

## Read by customer ID

```bash
curl http://localhost:8080/api/v1/customers/1001
```

## Read by email

```bash
curl 'http://localhost:8080/api/v1/customers/search?email=john@example.com'
```

## Customer moves West to East without data migration

Only profile region changes. Physical shard stays same.

```bash
curl -X PATCH http://localhost:8080/api/v1/customers/1001/region \
  -H 'Content-Type: application/json' \
  -d '{"newRegion":"US_EAST", "migrateShard": false}'
```

## Customer moves West to East with shard migration

POC does copy -> update lookup -> delete old. Production should add locking, outbox, checksum, idempotency, and retry.

```bash
curl -X PATCH http://localhost:8080/api/v1/customers/1001/region \
  -H 'Content-Type: application/json' \
  -d '{"newRegion":"US_EAST", "migrateShard": true}'
```

## Architecture

```text
Client -> API Gateway/LB -> Spring Boot Pods -> Shard Lookup DB -> Shard Router
                                      -> PgBouncer Proxy -> PostgreSQL Shard
                                      -> Redis Cache for frequent reads
```

## Interview talking points

- App pods do not connect directly to database shards; they connect to PgBouncer proxy endpoints.
- Hikari pool is kept small per app instance.
- PgBouncer multiplexes many app connections into fewer database connections.
- Shard lookup supports customer movement across regions.
- Read APIs can be served from cache or read replicas; write APIs should go to primary.
