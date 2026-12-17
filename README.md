![CI](https://github.com/aUpadhyay28/StreamPick/actions/workflows/ci.yml/badge.svg)

# StreamPick: Content Recommendation Platform

A Java REST backend for a streaming catalog. Users sign up, browse and search titles, keep a watchlist, rate
what they watched, and get personalized recommendations, each with a reason ("Because you like Sci-Fi,
Adventure").

**Stack:** Java 21 · Spring Boot 4 · Spring Security (JWT) · Spring Data JPA / Hibernate · PostgreSQL (H2 for
local runs and tests) · springdoc OpenAPI / Swagger UI · JUnit 5 · Mockito · Docker · GitHub Actions

## Features

| Area | What it does |
|---|---|
| **Auth** | Register and log in with email and password (BCrypt-hashed). Stateless JWT (HS256) access tokens. |
| **Roles** | `USER` and `ADMIN`. Anyone can browse the catalog; only `ADMIN` can add, edit or delete titles (`@PreAuthorize`). |
| **Catalog** | Search by title text, genre, type (movie/series) and year range, with pagination and sorting. |
| **Watchlist** | Add and remove titles; adding a title twice is rejected (unique constraint + 409). |
| **Ratings** | 1–5 stars, one per user per title, editable. Averages are kept on the title row with an atomic SQL update. |
| **Recommendations** | Content-based: genre-preference vector + cosine similarity, blended with a Bayesian-average quality score. |
| **Errors** | Every error is an RFC 9457 `application/problem+json` response; validation errors list each bad field. |
| **API docs** | Swagger UI at `/swagger-ui.html`, OpenAPI JSON at `/v3/api-docs`. |

## How recommendations work

The logic lives in [`ContentBasedRecommender`](src/main/java/com/streampick/recommendation/ContentBasedRecommender.java),
a plain Java class with no Spring or database code, so it is unit-tested in isolation.

1. **Build a taste profile.** Each signal adds weight to the genres of a title, split evenly across that title's
   genres (so a title with 5 genres doesn't count 5 times):
   - a rating adds `score − 3`, so 5★ = +2 and 1★ = −2 (disliked genres count *against* a title)
   - a watchlist entry adds +1
2. **Score unseen titles.** `score = 0.75 × cosine(profile, title genres) + 0.25 × quality`, where quality is the
   **Bayesian average** rating: `(5 × catalogMean + ratingSum) / (5 + ratingCount)`, scaled to 0–1. This stops a
   title with a single 5★ vote from outranking one with a hundred 4.5★ votes.
3. **Cold start / backfill.** A new user, or one whose taste matches too few titles, gets the best-rated titles
   ("Popular on StreamPick").

Titles the user already rated or saved are never recommended. The whole catalog is scored in memory, which is fine
for thousands of titles. A large catalog would precompute item vectors or narrow candidates first.

## API

| Method | Path | Auth | Description |
|---|---|---|---|
| POST | `/api/auth/register` | – | Create an account, returns a token |
| POST | `/api/auth/login` | – | Log in, returns a token |
| GET | `/api/auth/me` | user | Current user |
| GET | `/api/content` | – | Search: `q`, `genre`, `type`, `yearFrom`, `yearTo`, `page`, `size`, `sort` |
| GET | `/api/content/{id}` | – | One title |
| POST / PUT / DELETE | `/api/content[/{id}]` | admin | Manage the catalog |
| PUT / DELETE | `/api/content/{id}/rating` | user | Rate (body `{"score": 1-5}`) or remove a rating |
| GET | `/api/ratings/me` | user | My ratings |
| GET | `/api/watchlist` | user | My watchlist |
| PUT / DELETE | `/api/watchlist/{contentId}` | user | Add or remove a title |
| GET | `/api/recommendations?limit=10` | user | Personalized picks with reasons |

Example:

```bash
TOKEN=$(curl -s -X POST localhost:8080/api/auth/register -H 'Content-Type: application/json' \
  -d '{"email":"you@example.com","password":"password123","displayName":"You"}' | jq -r .token)

curl -s -X PUT localhost:8080/api/content/1/rating -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' -d '{"score":5}'

curl -s "localhost:8080/api/recommendations?limit=3" -H "Authorization: Bearer $TOKEN" | jq
```

## Running it

**Quick start (in-memory H2, no setup):**

```bash
./mvnw spring-boot:run          # Windows: mvnw.cmd spring-boot:run
```

Then open http://localhost:8080/swagger-ui.html. The app seeds 25 titles and an admin account
(`admin@streampick.dev`; the password comes from `ADMIN_PASSWORD`, default `change-me-admin`).

**With PostgreSQL in Docker:**

```bash
docker compose up --build
```

**Configuration** (environment variables):

| Variable | Purpose | Default |
|---|---|---|
| `JWT_SECRET` | Base64 HMAC key, at least 32 bytes (`openssl rand -base64 48`) | dev-only key, **override it** |
| `JWT_TTL` | Token lifetime (ISO-8601) | `PT2H` |
| `ADMIN_EMAIL` / `ADMIN_PASSWORD` | Seeded admin account | `admin@streampick.dev` / `change-me-admin` |
| `SEED_ENABLED` | Seed admin and catalog on an empty database | `true` |
| `SPRING_PROFILES_ACTIVE=postgres` + `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | Use PostgreSQL | H2 in memory |

## Tests

```bash
./mvnw verify
```

43 tests:

- **Unit (JUnit 5 + Mockito):** recommender maths (cosine, Bayesian smoothing, disliked genres, cold start),
  rating and watchlist services, auth service, JWT signing (tampered, expired and foreign-key tokens rejected).
- **Repository (`@DataJpaTest`):** search filters, pagination, `LIKE`-wildcard escaping, atomic rating updates.
- **End-to-end (`@SpringBootTest` + MockMvc):** 401 without a token, 403 for non-admins, validation errors,
  duplicate handling, and the full rate → recommend flow.

CI (GitHub Actions) runs the test suite, then builds the Docker image, starts it with PostgreSQL via Docker
Compose and smoke-tests the live API.

## Design notes

- **Atomic rating totals.** Ratings change `ratingSum`/`ratingCount` with a single
  `UPDATE … SET sum = sum + :delta`, not read-modify-write in Java, so concurrent ratings can't overwrite each other.
- **Stateless auth.** The JWT carries the user id and role, so requests need no session or user lookup. The
  trade-off is that a role change takes effect when the token expires.
- **Passwords are capped at 72 characters** because BCrypt ignores anything beyond 72 bytes.
- **DTOs at the edge.** Entities never leave the service layer, and `open-in-view` is off, so lazy-loading
  surprises surface in tests rather than production.

## Project layout

```
src/main/java/com/streampick
├── auth/            register, login, /me
├── security/        JWT service, filter, Spring Security config
├── content/         catalog entity, search specifications, admin CRUD
├── watchlist/       watchlist
├── rating/          ratings and atomic aggregates
├── recommendation/  content-based recommender + API
├── common/          error handling, pagination DTO
└── config/          OpenAPI, seed data
```
