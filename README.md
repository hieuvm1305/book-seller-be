# Book Seller API

Spring Boot REST API starter using Java 21, PostgreSQL, Spring Data JPA, Spring Security, validation, and Flyway.

## Run locally

Requirements: Java 21, Maven, and Docker Compose.

```bash
docker compose up -d db
mvn spring-boot:run
```

The API is available at `http://localhost:8080`. PostgreSQL defaults to `localhost:5432` with database `book_seller`, username `postgres`, and password `postgres`. Override with `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` for non-local environments. Do not use the development database credentials in production.

## Authentication

Authentication uses a server-side session cookie (`JSESSIONID`). Send the cookie received at login on subsequent requests.

- `POST /api/auth/register` — JSON `{ "firstName": "Ada", "lastName": "Lovelace", "email": "ada@example.com", "password": "correct-horse" }`
- `POST /api/auth/login` — JSON `{ "email": "ada@example.com", "password": "correct-horse" }`
- `POST /api/auth/logout` — invalidates the current session

Registration assigns the `CUSTOMER` role; clients cannot choose their role. Passwords are hashed with BCrypt. User responses never include the password hash.

## Seller shops

Assign seller accounts through a trusted admin workflow (role is deliberately not selectable during public registration). Sellers can create a shop and list their own shops. New shops start as `PENDING`; only `ACTIVE` shops are visible publicly. Shop approval/status administration is not yet exposed as an API.

- `POST /api/shops` — seller creates a shop with `name`, optional `description`, `contactEmail`, `contactPhone`, and `address`
- `GET /api/shops/mine` — list the authenticated seller's shops
- `GET /api/shops/{slug}` — fetch an active public shop
- `PUT /api/shops/{id}` — owner or admin updates shop details
