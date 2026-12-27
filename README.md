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

### Profile photo (implemented)
Set or replace a profile's photo.

- `PUT /api/profile/photo` (also accepted as `POST /api/profile/photo`)
- Request body (`application/json`):

```json
{
  "profileId": 1,
  "profilePhoto": "https://cdn.example.com/photos/me.jpg"
}
```

- Success: `200 OK` with the persisted profile:

```json
{
  "id": 1,
  "displayName": "Test User",
  "profilePhoto": "https://cdn.example.com/photos/me.jpg",
  "updatedAt": "2026-01-01T12:00:00Z"
}
```

- Validation: `profileId` is required and positive; `profilePhoto` is required,
must be an `http://` or `https://` URL without whitespace, and at most 2048 characters.
- Error codes (JSON `application/problem+json`):
  - `400 Bad Request` for invalid fields (with `errors` field messages) or malformed JSON
  - `404 Not Found` when `profileId` does not exist
  - `401 Unauthorized` when unauthenticated

#### Temporary security for this endpoint
Until the planned JWT authentication is implemented, the API is protected with
HTTP Basic auth using a single in-memory user configured in `application.yml`:

- `app.security.username` (default `demo`)
- `app.security.password` (default `demo-password`)

Send `Authorization: Basic <base64(username:password)>`. CSRF protection is
disabled for `/api/**` so JSON `PUT`/`POST` calls work. This bridge will be
replaced by JWT auth.
