# Account Service

Standalone Spring Boot 3.4.5 / Java 17 service for account management. It listens on port `8082` and stores accounts in the `accounts_db` MySQL schema.

## Build and run

```bash
mvn clean test
mvn spring-boot:run
```

The application requires the `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` environment variables: there are no built-in credentials. The database URL enables schema creation if it does not exist. Hibernate schema management is set to `update` (local educational default). Set `CUSTOMER_SERVICE_URL` to change the Customer Service base URL (default `http://localhost:8081`). The `/internal/**` endpoints require an `X-Internal-Token` header matching `INTERNAL_API_TOKEN` (set the same value on the Transaction Service); without it the service refuses to start.

## API

- `POST /api/accounts` creates an account. Body: `{"accountNumber":"ACC-1001","customerId":1,"balance":1250.000}`. Customer existence is checked with `GET /api/customers/{id}` before saving; new accounts always start `ACTIVE`.
- `GET /api/accounts` lists all accounts.
- `GET /api/accounts/{id}` fetches one account.
- `GET /api/accounts/customer/{customerId}` lists accounts for a customer.
- `PATCH /api/accounts/{id}/status?status=BLOCKED` changes status (`ACTIVE` or `BLOCKED`).
- `POST /internal/accounts/{id}/debit` and `POST /internal/accounts/{id}/credit` accept `{"amount":250}`. Both require an active account and a positive amount; debit additionally prevents overdrafts.

Invalid requests return `400`, missing accounts/customers return `404`, state/uniqueness/optimistic-lock conflicts return `409`, and Customer Service connectivity or upstream errors return `503`.

## Docker

```bash
docker build -t account-service .
docker run --rm -p 127.0.0.1:8082:8082 \
  -e DB_URL='jdbc:mysql://host.docker.internal:3306/accounts_db?createDatabaseIfNotExist=true&serverTimezone=UTC' \
  -e DB_USERNAME='<your-mysql-user>' -e DB_PASSWORD='<your-mysql-password>' \
  -e INTERNAL_API_TOKEN='<shared-internal-token>' \
  -e CUSTOMER_SERVICE_URL='http://host.docker.internal:8081' account-service
```
