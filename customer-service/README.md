# Customer Service (TP2)

Standalone Spring Boot 3.4.5 / Java 17 REST microservice using Spring Data JPA and MySQL. The Java package root is `tn.isetkebili.customer`.

## Run in Eclipse with XAMPP MySQL

1. Start **MySQL** in the XAMPP Control Panel (normally `localhost:3306`). Create the `customers_db` database in phpMyAdmin, or let the configured JDBC URL create it if the MySQL account permits that.
2. In Eclipse, choose **File → Import → Maven → Existing Maven Projects**, select this `customer-service` directory, and finish the import. Ensure the project JRE is Java 17 or newer.
3. Run `tn.isetkebili.customer.CustomerServiceApplication` as a Java application. The REST API listens on `http://localhost:8081`.

The default local database settings are `localhost:3306`, database `customers_db`, username `root`, and a blank password. Override them with `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD`, for example:

```bash
DB_URL='jdbc:mysql://localhost:3306/customers_db' DB_USERNAME=root DB_PASSWORD=secret mvn spring-boot:run
```

The application also reads the standard Spring datasource properties. Hibernate uses `ddl-auto=update`; the MySQL driver is `com.mysql.cj.jdbc.Driver`.

## Run with Docker Compose

From this directory, run:

```bash
docker compose up --build
```

Compose starts MySQL 8 and the service, exposing MySQL on port `3306` and the API on port `8081`. The Compose database uses a local development root password (`CHANGE_ME_STRONG_PASSWORD`); change it before using this setup beyond development. To stop the stack, run `docker compose down` (add `-v` to also delete the database volume).

## REST API

All endpoints are rooted at `/api/customers`:

| Method | Path | Success |
|---|---|---|
| `POST` | `/api/customers` | `201 Created` with created customer |
| `GET` | `/api/customers` | `200 OK` with customer array |
| `GET` | `/api/customers/{id}` | `200 OK` with customer |
| `PUT` | `/api/customers/{id}` | `200 OK` with updated customer |
| `DELETE` | `/api/customers/{id}` | `204 No Content` |

POST and PUT accept JSON with required `firstName`, `lastName`, and valid `email`; `phone` is optional:

```json
{
  "firstName": "Ada",
  "lastName": "Lovelace",
  "email": "ada@example.com",
  "phone": "+1 555 0100"
}
```

Emails are unique and normalized to lowercase. Errors are returned as JSON: invalid input as `400`, missing customers as `404`, and duplicate email or database uniqueness conflicts as `409`.

## Build and tests

```bash
mvn test
mvn package
```

The unit tests run without a MySQL instance.
