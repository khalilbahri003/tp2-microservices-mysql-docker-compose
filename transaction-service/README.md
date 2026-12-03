# Transaction Service

Standalone Spring Boot 3.4.5 / Java 17 service for recording account transfers. It listens on port `8083` and stores transaction records in MySQL database `transactions_db` (local defaults: `localhost:3306`, user `root`, blank password). Override the JDBC URL and credentials with `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD`. Hibernate uses `ddl-auto=update`.

Account service base URL defaults to `http://localhost:8082` and can be changed with `ACCOUNT_SERVICE_URL`. Notification service base URL defaults to `http://localhost:8084` and can be changed with `NOTIFICATION_SERVICE_URL`.

## Build and run

```sh
mvn test
mvn spring-boot:run
```

A multi-stage Docker image is defined in `Dockerfile` and exposes port `8083`.

## API

- `POST /api/transactions/transfer` — body: `{"sourceAccountId":1,"destinationAccountId":2,"amount":250}`
- `GET /api/transactions` — list transactions
- `GET /api/transactions/{id}` — retrieve one transaction
- `GET /api/transactions/account/{accountId}` — list transactions involving an account

Transfers require distinct, existing `ACTIVE` accounts and a positive amount. Each transfer is recorded as `PENDING` before account mutations. The service debits the source then credits the destination; if destination credit fails after a successful debit it attempts to refund the source. Transfer orchestration spans independent services and is **not** one atomic database transaction. Completed transfers trigger best-effort notifications to both account owners; notification failures do not reverse the transfer.
