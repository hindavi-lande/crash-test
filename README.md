# crash-test

This repository contains a Spring Boot backend for a dating application.

## Prerequisites
- Java 17
- Maven

## Build and run
### Run the app
```bash
mvn spring-boot:run
```

App runs on: http://localhost:8080

### Run tests
```bash
mvn test
```

## API (high level)
Base path: `/api`

Authentication uses JWT.
Include header:
- `Authorization: Bearer <token>`

Planned endpoints (implemented as the backend is built):
- `POST /api/auth/register`
- `POST /api/auth/login`
- Profile CRUD (protected)
- Browse profiles (protected)
- Like/match logic (protected)
- Messaging inside matches (protected)
