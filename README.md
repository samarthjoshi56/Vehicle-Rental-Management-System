# Vehicle Rental Management System

A full-stack vehicle rental platform built from the ground up. The first release will focus on a reliable backend, then add the web interface, automated tests, and deployment.

## Planned stack

- Java 21
- Spring Boot 3
- Spring Web, Spring Data JPA, Spring Security, Bean Validation
- MySQL
- Flyway database migrations
- Maven
- JUnit 5, Mockito, Testcontainers
- Docker and Docker Compose
- React + TypeScript frontend (later phase)

## Core capabilities

1. User registration, login, and role-based access (CUSTOMER, ADMIN).
2. Vehicle catalogue with search, filters, availability, pricing, and vehicle status.
3. Rental booking with date validation and protection against overlapping reservations.
4. Booking lifecycle: pending, confirmed, active, completed, cancelled.
5. Rental pricing, invoices, and payment-provider integration boundary.
6. Admin operations for vehicles, bookings, customers, and reports.
7. Validation, consistent error responses, audit fields, logging, and API documentation.

## Delivery roadmap

- [ ] Phase 0: Confirm requirements and project architecture.
- [ ] Phase 1: Create Spring Boot project, configuration, database migrations, and health endpoint.
- [ ] Phase 2: Implement users, authentication, and authorization.
- [ ] Phase 3: Implement vehicle catalogue and admin management.
- [ ] Phase 4: Implement availability and booking rules.
- [ ] Phase 5: Implement pricing, invoices, and payment integration boundary.
- [ ] Phase 6: Add integration tests, API documentation, and security checks.
- [ ] Phase 7: Build React frontend and connect it to the API.
- [ ] Phase 8: Add Docker deployment, CI pipeline, and deployment documentation.

## Engineering rules

- Keep business logic in service classes, not controllers.
- Use DTOs for API requests and responses. Do not expose JPA entities.
- Use database constraints and transactions for booking integrity.
- Store secrets in environment variables. Never commit credentials.
- Add tests for each feature before marking it complete.
- Document setup commands and API behavior.

## Status

Project setup has not started. This repository currently contains the project plan only.
