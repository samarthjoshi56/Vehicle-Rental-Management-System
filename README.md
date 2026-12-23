# RoadReady — Vehicle Rental Management System

A full-stack vehicle rental application. The repository contains a Spring Boot REST API and a React + TypeScript web client.

## Technology

- Java 21, Spring Boot 3.5, Spring Security, JWT
- MySQL 8.4, Spring Data JPA, Hibernate, Flyway
- Maven, JUnit 5, Mockito
- React 19, TypeScript, Vite
- Docker Compose, GitHub Actions

## Features implemented

### Customer
- Register and sign in with email and password.
- Browse and filter active vehicles.
- Create date-based bookings and view the calculated rental price.
- View booking history and cancel eligible future bookings.

### Administrator
- Manage vehicle details and availability status.
- View all vehicles, including inactive and maintenance vehicles.
- View all bookings and mark eligible completed rentals as complete.
- Admin access is role-protected. Public registration always creates a CUSTOMER account.

### Platform
- BCrypt password hashing and stateless JWT authentication.
- Request validation and consistent API error responses.
- Database schema migrations and sample development vehicles.
- Transactional vehicle locking and overlap checks to prevent double booking.
- Razorpay order creation, server-side payment-signature verification, payment status, and downloadable PDF invoices.
- Swagger UI, Actuator health endpoint, Docker setup, and CI build jobs.

## Run the full application with Docker

Requirements: Docker Desktop or Docker Engine with Compose.

1. Copy `.env.example` to `.env`.
2. Change the database passwords and JWT secret in `.env`.
3. Run:

```bash
docker compose up --build
```

Open:
- Web app: http://localhost:5173
- API: http://localhost:8080
- Swagger UI: http://localhost:8080/swagger-ui.html
- Health: http://localhost:8080/actuator/health

The database migration inserts four sample vehicles.

## Tests

Run `mvn --batch-mode verify` to execute unit tests and MySQL integration tests. The integration tests use Testcontainers, so Docker must be available.

## Run without Docker

Start MySQL 8.4 and create a database named `vehicle_rental`.

Backend:

```bash
mvn spring-boot:run
```

Frontend, in another terminal:

```bash
cd frontend
cp .env.example .env
npm install
npm run dev
```

## Create the first administrator

1. Register a normal account in the web app.
2. Run this SQL against the database, using that account's email:

```sql
UPDATE users SET role = 'ADMIN' WHERE email = 'admin@example.com';
```

3. Sign out and sign in again so the application loads the new role.

Do not add a public admin-registration endpoint.

## API overview

| Method | Endpoint | Access |
|---|---|---|
| POST | /api/v1/auth/register | Public |
| POST | /api/v1/auth/login | Public |
| GET | /api/v1/users/me | Authenticated |
| GET | /api/v1/vehicles | Public |
| GET | /api/v1/vehicles/{id} | Public |
| GET | /api/v1/vehicles/admin | ADMIN |
| POST | /api/v1/vehicles | ADMIN |
| PUT | /api/v1/vehicles/{id} | ADMIN |
| PATCH | /api/v1/vehicles/{id}/status | ADMIN |
| POST | /api/v1/bookings | Authenticated |
| GET | /api/v1/bookings/me | Authenticated |
| GET | /api/v1/bookings | ADMIN |
| PATCH | /api/v1/bookings/{id}/cancel | Owner / ADMIN |
| PATCH | /api/v1/bookings/{id}/complete | ADMIN |
| POST | /api/v1/payments/bookings/{bookingId}/checkout | Booking owner |
| POST | /api/v1/payments/verify | Booking owner |
| GET | /api/v1/payments/bookings/{bookingId} | Booking owner |
| GET | /api/v1/payments/bookings/{bookingId}/invoice | Booking owner |

Booking dates use a half-open interval: the start date is included and the end date is excluded. A four-day booking from Monday to Friday costs four daily rates.

## Configuration and security

Set `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET`, `JWT_EXPIRATION_MS`, `RAZORPAY_KEY_ID`, and `RAZORPAY_KEY_SECRET` through environment variables. Use Razorpay test-mode credentials for development. Payment checkout remains unavailable until test or live credentials are configured. Set `app.cors.allowed-origins` to the exact frontend origins used in deployment. Use a randomly generated Base64 JWT secret of at least 32 bytes. The example secret is for local development only.

## Remaining production work

- Razorpay webhook reconciliation and refund workflow.
- Expanded integration and concurrency tests against MySQL.
- Production deployment, monitoring, backups, and security review.


## Current production deployment

The current Vercel production frontend uses Supabase for authentication, PostgreSQL, row-level security, booking RPCs, and Edge Functions. It does **not** call the Spring Boot/MySQL API in this repository. The Spring Boot implementation is a separate backend and must not be assumed to be deployed or connected to the Vercel site. See [Security Hardening](docs/SECURITY_HARDENING.md) and [Razorpay Setup](docs/PAYMENTS_SETUP.md) for the live Supabase architecture and payment setup. Razorpay checkout remains disabled until merchant test credentials and the webhook secret are configured in Supabase Edge Function secrets.
