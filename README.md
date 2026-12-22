# Home Repair Service Hub — Lab 02

Spring Boot 4.1.2 (Java 21) REST API implementing the **Lab 02** foundation for **Home Repair Service Hub**: `CustomerProfile` and `RepairRequest` modules backed by Spring Data JPA and a persistent relational database.

> **Scope note (Lab 02):** This submission implements only the `CustomerProfile` and `RepairRequest` modules with DTO-based APIs, validation, JPA persistence, and tag/owner queries. Provider accounts, quotes, bookings, private addresses, job tracking, authentication, pagination, and a custom global error handler are intentionally outside Lab 02.

## Tech Stack

- **Java:** 21
- **Framework:** Spring Boot `4.1.2` (`spring-boot-starter-webmvc`, `spring-boot-starter-data-jpa`, `spring-boot-starter-validation`)
- **Database:** H2 file-based relational database (`2.4.240`, default with immediate flush `WRITE_DELAY=0`) with PostgreSQL JDBC driver (`42.7.14`) ready for override via environment variables
- **Testing:** Spring Boot MVC Test (`spring-boot-starter-webmvc-test`, JUnit 5, MockMvc)

## Project Structure

Base package: `edu.sst.homerepairservicehub`

- `HomeRepairServiceHubApplication.java` — Spring Boot entry point
- `entity/`
  - `CustomerProfile.java` — customer profile entity with unique `email`, `@ElementCollection` `tags`, and inverse `@OneToMany(mappedBy = "owner")` listings
  - `RepairRequest.java` — repair request entity with `@ElementCollection` `tags` and required `@ManyToOne` `owner` FK (`owner_id`)
- `repository/`
  - `CustomerProfileRepository.java` — extends `JpaRepository<CustomerProfile, Long>`; adds `findByEmailIgnoreCase` and JPQL `findDistinctByTag`
  - `RepairRequestRepository.java` — extends `JpaRepository<RepairRequest, Long>`; adds JPQL `findDistinctByTag` and `findByOwner_Id`
- `dto/`
  - `CustomerProfileCreateRequest`, `CustomerProfileReplaceRequest`, `CustomerProfilePatchRequest`, `CustomerProfileResponse`
  - `RepairRequestCreateRequest`, `RepairRequestReplaceRequest`, `RepairRequestPatchRequest`, `RepairRequestResponse`
- `service/`
  - `CustomerProfileService.java`, `RepairRequestService.java`, `InputNormalizer.java`
- `controller/`
  - `CustomerProfileController.java` (`/api/profiles`)
  - `RepairRequestController.java` (`/api/listings`)
- `postman/Home-Repair-Service-Hub-Lab02.postman_collection.json` — Postman v2.1 collection with assertions

## Setup & Running Locally

### Prerequisites

- JDK 21+
- Maven 3.9+ (or use your IDE's bundled Maven)

### Run the Application

```powershell
mvn spring-boot:run
```

Or build and run the executable JAR:

```powershell
mvn package
java -jar target\home-repair-service-hub-0.0.1-SNAPSHOT.jar
```

The API listens on `http://localhost:8080` by default.

### Run Tests

```powershell
mvn test
```

## Database Configuration

By default, `src/main/resources/application.properties` connects to a **file-based H2 database** stored under `./data/homerepairservicehub` (gitignored so local data is never committed):

```properties
spring.datasource.url=${DB_URL:jdbc:h2:file:./data/homerepairservicehub;WRITE_DELAY=0}
spring.datasource.username=${DB_USERNAME:sa}
spring.datasource.password=${DB_PASSWORD:}
spring.jpa.hibernate.ddl-auto=update
spring.jpa.open-in-view=false
```

- `WRITE_DELAY=0` ensures every committed transaction flushes immediately to disk so data survives even an abrupt restart.
- `spring.jpa.open-in-view=false` ensures all lazy JPA relationships (`tags`, `owner`) are resolved inside `@Transactional` service boundaries.
- Tests (`src/test/resources/application.properties`) use an isolated in-memory H2 database with `create-drop`.

### Optional: PostgreSQL

The PostgreSQL driver is included on the runtime classpath. Override the datasource with environment variables without changing code:

```powershell
$env:DB_URL = "jdbc:postgresql://localhost:5432/homerepairservicehub"
$env:DB_USERNAME = "postgres"
$env:DB_PASSWORD = "your-password"
mvn spring-boot:run
```

## API Endpoints

### `CustomerProfileController` (`/api/profiles`)

| Method | Path | Java Method | Success Status | Error Statuses |
| :--- | :--- | :--- | :--- | :--- |
| `POST` | `/api/profiles` | `create` | `201 Created` (+ `Location`) | `400`, `409` |
| `GET` | `/api/profiles` | `findAll` | `200 OK` | — |
| `GET` | `/api/profiles/{id}` | `findById` | `200 OK` | `400`, `404` |
| `PUT` | `/api/profiles/{id}` | `replace` | `200 OK` | `400`, `404`, `409` |
| `PATCH` | `/api/profiles/{id}` | `patch` | `200 OK` | `400`, `404`, `409` |
| `GET` | `/api/profiles/search?tag=...` | `searchByTag` | `200 OK` (`[]` if none) | `400` |

### `RepairRequestController` (`/api/listings`)

| Method | Path | Java Method | Success Status | Error Statuses |
| :--- | :--- | :--- | :--- | :--- |
| `POST` | `/api/listings` | `create` | `201 Created` (+ `Location`) | `400`, `404` |
| `GET` | `/api/listings` | `findAll` | `200 OK` | — |
| `GET` | `/api/listings/{id}` | `findById` | `200 OK` | `400`, `404` |
| `PUT` | `/api/listings/{id}` | `replace` | `200 OK` | `400`, `404` |
| `PATCH` | `/api/listings/{id}` | `patch` | `200 OK` | `400`, `404` |
| `GET` | `/api/listings/search?tag=...` | `searchByTag` | `200 OK` (`[]` if none) | `400` |
| `GET` | `/api/listings/by-owner/{ownerId}` | `findByOwnerId` | `200 OK` (`[]` if owner exists with none) | `400`, `404` |

## Endpoint Examples (Walkthrough Sample)

### 1. Create `Sam Patel` (`POST /api/profiles`)

```bash
curl -i -X POST http://localhost:8080/api/profiles \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Sam Patel",
    "email": "sam@example.test",
    "description": "Customer in North District",
    "tags": ["north-district"]
  }'
```

Response (`201 Created`, `Location: http://localhost:8080/api/profiles/1`):

```json
{
  "id": 1,
  "name": "Sam Patel",
  "email": "sam@example.test",
  "description": "Customer in North District",
  "tags": ["north-district"],
  "createdAt": "2026-12-22T17:47:21.417106300Z",
  "updatedAt": "2026-12-22T17:47:21.417106300Z"
}
```

### 2. Create `Leaking kitchen tap` (`POST /api/listings`)

```bash
curl -i -X POST http://localhost:8080/api/listings \
  -H "Content-Type: application/json" \
  -d '{
    "title": "Leaking kitchen tap",
    "description": "Kitchen tap leaks at the base",
    "tags": ["plumbing"],
    "ownerId": 1
  }'
```

Response (`201 Created`, `Location: http://localhost:8080/api/listings/1`):

```json
{
  "id": 1,
  "title": "Leaking kitchen tap",
  "description": "Kitchen tap leaks at the base",
  "tags": ["plumbing"],
  "ownerId": 1,
  "ownerName": "Sam Patel",
  "createdAt": "2026-12-22T17:47:21.619797100Z",
  "updatedAt": "2026-12-22T17:47:21.619797100Z"
}
```

### 3. Mixed-Case Tag Search & Lookup by Owner

```bash
curl "http://localhost:8080/api/profiles/search?tag=NoRtH-DiStRiCt"
curl "http://localhost:8080/api/listings/search?tag=PLUMBING"
curl "http://localhost:8080/api/listings/by-owner/1"
```

### 4. Replace (`PUT`) vs Partial Update (`PATCH`)

```bash
# PUT requires all editable fields and preserves the generated id
curl -X PUT http://localhost:8080/api/profiles/1 \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Sam R. Patel",
    "email": "sam@example.test",
    "description": "Customer in North District (evenings)",
    "tags": ["north-district", "evenings"]
  }'

# PATCH updates only supplied non-null fields; explicit null leaves existing values intact
curl -X PATCH http://localhost:8080/api/profiles/1 \
  -H "Content-Type: application/json" \
  -d '{
    "name": null,
    "description": "Customer in North District - verified",
    "tags": null
  }'
```

### 5. Error Examples

Spring Boot's default error body is enabled with `spring.web.error.include-message=always` and `spring.web.error.include-binding-errors=always` (no custom global error handler):

- Duplicate email (`409 Conflict`):
  ```json
  {"timestamp":"2026-12-22T17:47:21.661Z","status":409,"error":"Conflict","message":"A customer profile with contact email already exists: SAM@EXAMPLE.TEST","path":"/api/profiles"}
  ```
- Unknown owner (`404 Not Found`):
  ```json
  {"timestamp":"2026-12-22T17:47:21.713Z","status":404,"error":"Not Found","message":"Customer profile not found: 9999","path":"/api/listings/by-owner/9999"}
  ```
- Blank search tag (`400 Bad Request`):
  ```json
  {"timestamp":"2026-12-22T17:47:21.727Z","status":400,"error":"Bad Request","message":"tag must not be blank","path":"/api/profiles/search"}
  ```

## DTO & Domain Design Decisions

1. **Separate immutable DTOs (Java records):**
   - `CreateRequest` and `ReplaceRequest` require all editable fields (`@NotBlank`, `@Email`, `@NotEmpty`, `@NotNull`, `@Positive`).
   - `PatchRequest` keeps fields nullable so omitted fields do not fail validation, while non-null values are validated (`@Pattern(regexp = "(?s).*\\S.*")` rejects empty/whitespace strings, `@Email` validates format, `@Size(min = 1)` rejects `[]`, element-level `@NotBlank` rejects blank/null tags, `@Positive` rejects non-positive `ownerId`).
   - `Response` DTOs expose generated `id`, domain fields, and `createdAt`/`updatedAt` timestamps without leaking JPA entities or lazy collections (`owner`, `listings`). `RepairRequestResponse` includes `ownerId` and read-only `ownerName`.
2. **PUT vs PATCH & Explicit `null` Handling:**
   - `PUT` replaces the full editable state while preserving the generated `id` and `createdAt`.
   - `PATCH` uses **ignore-null semantics**: both omitted fields and explicit JSON `null` values deserialize to `null` and leave the existing persisted value unchanged. Because all domain fields are required and non-nullable, explicit `null` cannot wipe required state; invalid non-null inputs return `400 Bad Request`.
   - Tag-only updates explicitly bump `updatedAt` in entity `setTags(...)`.
3. **Email Uniqueness:**
   - Checked case-insensitively in `CustomerProfileService` via `CustomerProfileRepository.findByEmailIgnoreCase(...)` (allowing a profile to keep its own email on `PUT`/`PATCH`), reinforced by a unique column constraint and `DataIntegrityViolationException` translation to `409 Conflict` via `saveAndFlush`.
   - Trimmed email casing is preserved as submitted while uniqueness checks ignore case.
4. **Tags & JPQL Queries:**
   - Tags are trimmed and deduplicated case-insensitively on write (preserving first-seen trimmed casing) and returned sorted case-insensitively for deterministic responses.
   - `findDistinctByTag` uses bound-parameter JPQL (`SELECT DISTINCT ... JOIN ...tags t WHERE LOWER(t) = LOWER(:tag) ORDER BY ...id ASC`) so whole-tag matches are case-insensitive and return each entity once.
   - `findByOwnerId` checks `customerProfileRepository.existsById(ownerId)` first (`404` for unknown owner, `200 []` for an existing owner with no listings), then queries `RepairRequestRepository.findByOwner_Id(ownerId)` using `JOIN FETCH r.owner`.

## Postman Collection & Checklist

Import [`postman/Home-Repair-Service-Hub-Lab02.postman_collection.json`](postman/Home-Repair-Service-Hub-Lab02.postman_collection.json) into Postman. It uses `baseUrl = http://localhost:8080` and captures `profileId`, `secondProfileId`, and `listingId` automatically when run in order:

- [x] `01 - Walkthrough Sample` — Create Sam Patel (`201`), create Leaking kitchen tap (`201`), mixed-case tag search for both (`200`), listings by owner (`200`)
- [x] `02 - CustomerProfile CRUD` — List (`200`), get by ID (`200`), create Maya Nair (`201`), `PUT` replace (`200`), `PATCH` with explicit `null` (`200`)
- [x] `03 - RepairRequest CRUD` — List (`200`), get by ID (`200`), `PUT` replace (`200`), `PATCH` with explicit `null` (`200`)
- [x] `04 - Error and Edge Cases` — No-match searches (`200 []`), blank tag (`400`), invalid input (`400`), duplicate mixed-case email (`409`), missing profile (`404`), unknown owner on create (`404`) and lookup (`404`), existing owner with no listings (`200 []`)

## Verification Results

### 1. Automated Integration Tests

Command run: `mvn package` (`HomeRepairServiceHubApplicationTests`, 8 tests):

- `Tests run: 8, Failures: 0, Errors: 0, Skipped: 0` — `BUILD SUCCESS`
- Covered: walkthrough sample & DTO field checks (no entity leakage), `PUT` full replace + keeping own email, `PATCH` partial update & explicit `null` preservation for both modules, duplicate mixed-case email `409` on `POST`/`PUT`/`PATCH`, missing record & unknown `ownerId` `404` responses, invalid input / blank tag / non-numeric ID `400` responses, mixed-case whole-tag JPQL `DISTINCT` search & empty-array no-match responses.

### 2. Live Server Restart Persistence Check

Run against `target\home-repair-service-hub-0.0.1-SNAPSHOT.jar` using the default file-based H2 database (`./data/homerepairservicehub;WRITE_DELAY=0`):

1. Started server #1 on port `18080`:
   - `POST /api/profiles` created Sam Patel (`id: 1`, `tags: ["north-district"]`) -> `201`.
   - `POST /api/listings` created Leaking kitchen tap (`id: 1`, `ownerId: 1`, `ownerName: "Sam Patel"`, `tags: ["plumbing"]`) -> `201`.
   - `POST /api/profiles` with `"SAM@EXAMPLE.TEST"` -> `409` with message `"A customer profile with contact email already exists: SAM@EXAMPLE.TEST"`.
   - `GET /api/listings/by-owner/9999` -> `404` with message `"Customer profile not found: 9999"`.
   - `GET /api/profiles/search?tag=%20%20` -> `400` with message `"tag must not be blank"`.
   - `PATCH /api/profiles/1` with `{"name":null,"description":"Customer in North District - verified","tags":null}` -> `200`, preserving `name` and `tags`.
2. Stopped server #1 abruptly (`Stop-Process -Force`).
3. Started server #2 on port `18081` pointing to the same H2 file database:
   - `GET /api/profiles` and `GET /api/profiles/search?tag=NoRtH-DiStRiCt` returned Sam Patel with `"description": "Customer in North District - verified"`.
   - `GET /api/listings`, `GET /api/listings/search?tag=PLUMBING`, and `GET /api/listings/by-owner/1` all returned Leaking kitchen tap (`id: 1`, `ownerId: 1`).
