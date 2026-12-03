# Transaction Service

Standalone Spring Boot 3.4.5 / Java 17 service for recording account transfers. It listens on port `8083` and stores transaction records in MySQL database `transactions_db`. The application requires the `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` environment variables: there are no built-in credentials. Hibernate uses `ddl-auto=update` (local educational default).

Account service base URL defaults to `http://localhost:8082` and can be changed with `ACCOUNT_SERVICE_URL`. Notification service base URL defaults to `http://localhost:8084` and can be changed with `NOTIFICATION_SERVICE_URL`. This service also requires `INTERNAL_API_TOKEN`: set the same value on the Account Service, which uses it to authenticate the internal debit/credit calls.

## Build and run

```sh
mvn test
mvn spring-boot:run
```

A multi-stage Docker image is defined in `Dockerfile` and exposes port `8083`.

## API

- `POST /api/transactions/transfer` — body: `{"sourceAccountId":1,"destinationAccountId":2,"amount":250}`; optional `Idempotency-Key` header: repeating the request with the same key returns the existing transaction instead of creating a duplicate transfer
- `GET /api/transactions` — list transactions
- `GET /api/transactions/{id}` — retrieve one transaction
- `GET /api/transactions/account/{accountId}` — list transactions involving an account

Transfers require distinct, existing `ACTIVE` accounts and a positive amount. Each transfer is recorded as `PENDING` before account mutations. The service debits the source then credits the destination; if destination credit fails after a successful debit it attempts to refund the source. Transfer orchestration spans independent services and is **not** one atomic database transaction. Completed transfers trigger best-effort notifications to both account owners; notification failures do not reverse the transfer.
