# crash-test

This repository contains a Spring Boot backend for a dating application with JWT authentication,
user profiles, match preferences and a ranked "perfect match" search.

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

`mvn test` runs the unit tests, the Spring context smoke test and the MockMvc integration tests
(classes named `*IT`) against the in-memory H2 database.

## Build hygiene
The repository root `.gitignore` ignores generated build output (`target/`), surefire/failsafe
reports and JVM dump files (`*.dump`, `*.dumpstream`), IDE metadata (`.classpath`, `.project`,
`.settings/`, `.idea/`, `*.iml`), logs and OS temp files. Generated and IDE files should never be
staged for commit; source files, `pom.xml`, `application.yml` and this README remain tracked.

## API
Base path: `/api`

Authentication uses stateless JWT bearer tokens. Protected endpoints require:
- `Authorization: Bearer <token>`

Auth endpoints (`/api/auth/**`) are public. All other endpoints return `401` with the uniform
error shape when the bearer token is missing or invalid.

### Error shape
All errors use one JSON shape:

```json
{
  "timestamp": "2026-01-01T12:00:00Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed",
  "path": "/api/preferences",
  "fieldErrors": {
    "minAge": "minAge must be at least 18"
  }
}
```

`fieldErrors` is only present for validation errors. Unexpected errors return `500` with a generic
message and never leak stack traces.

### Paging conventions
Paginated endpoints accept `page` (0-based, default `0`) and `size` (default `20`, maximum `100`).
Responses use the shared shape:

```json
{
  "items": [],
  "page": 0,
  "size": 20,
  "totalElements": 0,
  "totalPages": 0,
  "first": true,
  "last": true,
  "hasNext": false
}
```

### Authentication

#### `POST /api/auth/register` (public)
Creates a user with a BCrypt-hashed password and an initial profile. Returns `201` with a JWT and
the user summary. Duplicate emails return `409`.

Request body:
```json
{
  "email": "alice@example.com",
  "password": "password123",
  "displayName": "Alice",
  "gender": "FEMALE",
  "age": 30,
  "city": "Pune",
  "interests": ["music", "hiking"]
}
```

`email` and `password` are required (password 8-100 characters). Profile fields are optional at
registration; `displayName` defaults to the email local part.

Response:
```json
{
  "token": "<jwt>",
  "tokenType": "Bearer",
  "expiresInSeconds": 3600,
  "user": {
    "id": 1,
    "displayName": "Alice",
    "gender": "FEMALE",
    "age": 30,
    "city": "Pune",
    "interests": ["music", "hiking"]
  }
}
```

#### `POST /api/auth/login` (public)
Returns `200` with a fresh JWT and user summary. Wrong credentials return `401`.

Request body:
```json
{
  "email": "alice@example.com",
  "password": "password123"
}
```

### Registered users

#### `GET /api/users` (authenticated)
Returns registered profiles excluding the authenticated caller, paginated. Sensitive fields
(`email`, password hash, roles) are never included.

Query parameters:
- `page` (optional, default `0`)
- `size` (optional, default `20`, max `100`)
- `sort` (optional, `property,direction`, e.g. `age,desc`; supported properties: `id`,
  `displayName`, `age`, `city`, `gender`, `createdAt`, `updatedAt`; direction `asc`/`desc`)

Example response:
```json
{
  "items": [
    {
      "id": 2,
      "displayName": "Bob",
      "gender": "MALE",
      "age": 31,
      "city": "Pune",
      "interests": ["music", "travel"]
    }
  ],
  "page": 0,
  "size": 20,
  "totalElements": 1,
  "totalPages": 1,
  "first": true,
  "last": true,
  "hasNext": false
}
```

### Match preferences

#### `GET /api/preferences` (authenticated)
Returns the authenticated caller's saved match preferences. Returns `404` in the uniform error
shape when the caller has no saved preferences.

Response:
```json
{
  "id": 1,
  "preferredGender": "FEMALE",
  "minAge": 25,
  "maxAge": 35,
  "preferredCity": "Pune",
  "preferredInterests": ["music", "hiking"],
  "updatedAt": "2026-01-01T12:00:00Z"
}
```

#### `PUT /api/preferences` (authenticated)
Creates or updates the caller's single preference record idempotently and returns `200` with the
saved preferences.

Request body:
```json
{
  "preferredGender": "FEMALE",
  "minAge": 25,
  "maxAge": 35,
  "preferredCity": "Pune",
  "preferredInterests": ["music", "hiking"]
}
```

Validation:
- At least one criterion must be supplied.
- `preferredGender` is optional (`MALE`, `FEMALE`, `OTHER`); omitted means any gender.
- `minAge` and `maxAge` are optional, each between `18` and `120`, and `minAge <= maxAge`.
- `preferredCity` max 100 characters; at most 50 interests, each max 50 characters.
- Invalid input returns `400` with field-level details in `fieldErrors`.

### Perfect match search

#### `GET /api/matches/search` (authenticated)
Finds and ranks candidate profiles against the caller's saved match preferences, with optional
request filters that override the saved values (`gender`, `minAge`, `maxAge`, `city`, `interest`).
The caller is always excluded, along with soft-deleted profiles/users.

Query parameters:
- `gender` (optional; overrides preferred gender)
- `minAge`, `maxAge` (optional, 18-120, `minAge <= maxAge`; override preference age range)
- `city` (optional; overrides preferred city)
- `interest` (optional; added to desired interests and acts as a required filter)
- `page` (optional, default `0`)
- `size` (optional, default `20`, max `100`)

If the caller has no saved preferences and no filter is supplied, the endpoint returns `400`.
When no saved preferences exist but filters are supplied, the filters drive the search.

Scoring/filtering behavior:
- Hard constraints: preferred gender and age range, plus any `interest` query filter. Candidates
  failing these are excluded.
- Ranking score (0.0 to 1.0, rounded to 4 decimals) is the weighted average of applicable criteria:
  - interests overlap: weight `0.5` (shared desired interests / desired interests)
  - age proximity: weight `0.3` (closer to the midpoint of the preferred range scores higher)
  - city match: weight `0.2` (case-insensitive exact city match)
- Results are sorted by score descending, then candidate `userId` ascending for deterministic ties.
- Each result includes `score`, `matchedCriteria` (e.g. `GENDER`, `AGE_RANGE`, `CITY`,
  `INTEREST:music`) and `matchedInterests` so ranking is transparent.

Example response for `?page=0&size=20`:
```json
{
  "items": [
    {
      "userId": 2,
      "displayName": "Bob",
      "gender": "MALE",
      "age": 31,
      "city": "Pune",
      "interests": ["music", "travel"],
      "score": 0.875,
      "matchedCriteria": ["GENDER", "AGE_RANGE", "CITY", "INTEREST:music"],
      "matchedInterests": ["music"]
    }
  ],
  "page": 0,
  "size": 20,
  "totalElements": 1,
  "totalPages": 1,
  "first": true,
  "last": true,
  "hasNext": false
}
```
