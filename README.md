# Mobile Number Portability Service

## Overview

Mobile Number Portability (MNP) lets a subscriber keep their phone number when moving to another mobile operator.

This service manages porting requests between Vodafone, Etisalat and Orange. The new operator (the recipient) submits a request, the operator that currently holds the number (the donor) accepts or rejects it, and a request that nobody answers is canceled automatically. It consists of a REST API, a small web UI and an Oracle database.

## Tech stack

- Java 21 and Spring Boot 4.2.1
- Oracle Database Free 23ai (image `gvenzl/oracle-free:23-slim-faststart`; recent builds report themselves as 26ai)
- Flyway
- Angular 22, served by nginx
- Docker Compose

## Note on the database

The specification asks for MySQL. This implementation uses Oracle Database instead. The schema and the seed data (operators and number ranges) are Flyway scripts in [`src/main/resources/db/migration`](src/main/resources/db/migration): [`V1__create_schema.sql`](src/main/resources/db/migration/V1__create_schema.sql) and [`V2__insert_initial_data.sql`](src/main/resources/db/migration/V2__insert_initial_data.sql). They run automatically when the application starts, so no manual database setup is needed.

## Run with Docker (preferred)

**Prerequisites:** Git, Docker with Docker Compose v2, and free ports 1521, 8080 and 4200.

```bash
git clone https://github.com/a7med3del1973/mnp-service.git && cd mnp-service
docker compose up -d --build
```

| Container | What it is | Address |
|---|---|---|
| `mnp-web` | Web UI (nginx), proxies `/api` to the API | http://localhost:4200 |
| `mnp-app` | REST API (Spring Boot) | http://localhost:8080/api/v1 (health: http://localhost:8080/actuator/health) |
| `mnp-oracle` | Oracle Database | `localhost:1521`, service `FREEPDB1`, user `mnp` |

The first start takes several minutes: Docker downloads the base images (about 1.3 GB for Oracle) and the build downloads the Maven and npm dependencies. Later starts are much faster. The containers start in order (database, API, UI), each waiting for the previous one to be healthy. Check them with `docker compose ps`.

### Configuration (optional)

The defaults work as they are. To change them, copy `.env.example` to `.env` and edit it:

```bash
cp .env.example .env
```

| Variable | Purpose |
|---|---|
| `ORACLE_PASSWORD` | Password of the Oracle `SYS` and `SYSTEM` users |
| `DB_USERNAME`, `DB_PASSWORD` | Database user of the application |
| `CORS_ALLOWED_ORIGINS` | Browser origins allowed to call the API directly |

The database passwords and user are applied only when the database volume is first created. To change them later, reset the data.

### Stop and reset

```bash
docker compose down       # stop, keep the data
docker compose down -v    # stop and delete the database
```

## Run locally for development

**Prerequisites:** Docker, JDK 21, and Node.js 22.22.3+, 24.15+ or 26+.

The local backend and frontend use the same ports as the containers, so stop those two first if the full stack is running:

```bash
docker compose stop app web
```

**1. Database**

```bash
docker compose up -d --wait oracle
```

**2. Backend** (http://localhost:8080). `JAVA_HOME` must point to JDK 21.

```bash
export JAVA_HOME=/path/to/jdk-21
./mvnw spring-boot:run
```

In Windows PowerShell:

```powershell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-21"
.\mvnw.cmd spring-boot:run
```

The backend connects with the default database settings. `mvnw` does not read `.env`, so if you changed the credentials, also set `DB_USERNAME` and `DB_PASSWORD` in this shell.

**3. Frontend** (http://localhost:4200), in a second terminal:

```bash
cd frontend
npm ci
npm start
```

The development server forwards `/api` to http://localhost:8080 ([`proxy.conf.json`](frontend/proxy.conf.json)).

## Authentication (mock😁)

There is no real authentication. Every `/api` request names the calling operator in the `organization` header:

| Header value | Operator |
|---|---|
| `vodafone` | Vodafone |
| `orange` | Orange |
| `etisalat` | Etisalat |

A missing or unknown value returns `401`. In the UI, choose the operator in the selector in the top bar; the choice is remembered in the browser.

## Business rules

### Porting flow

```mermaid
stateDiagram-v2
    [*] --> PENDING : recipient submits
    PENDING --> ACCEPTED : donor accepts
    PENDING --> REJECTED : donor rejects
    PENDING --> CANCELED : 2-minute timeout
    ACCEPTED --> [*]
    REJECTED --> [*]
    CANCELED --> [*]
```

`ACCEPTED`, `REJECTED` and `CANCELED` are final.

### Rules

- A request covers a single phone number: 11 digits starting with `01`.
- The operator that submits the request is the recipient.
- The donor is the operator that currently holds the number. This is the recipient of the latest accepted request for it, or the owner of its number range if it has never been ported.
- A recipient cannot request a number it already holds.
- A number can have only one pending request at a time.
- Only the donor can accept or reject a request.
- **Visibility:** the recipient and the donor see a request in any status. Other operators see it only once it is `ACCEPTED`.
- **Timeout:** a job runs every 30 seconds and cancels requests that have been pending for more than 2 minutes.

### Number ranges

| Operator | Numbers |
|---|---|
| Vodafone | `01000000000` to `01099999999` |
| Etisalat | `01100000000` to `01199999999` |
| Orange | `01200000000` to `01299999999` |

## API reference

All `/api` endpoints require the `organization` header.

| Method | Path | Description | Success |
|---|---|---|---|
| `POST` | `/api/v1/porting-requests` | Submit a request, body `{"phoneNumber":"01000000001"}` | `201` with `Location` |
| `POST` | `/api/v1/porting-requests/{id}/accept` | Accept a pending request (donor only) | `200` |
| `POST` | `/api/v1/porting-requests/{id}/reject` | Reject a pending request (donor only) | `200` |
| `GET` | `/api/v1/porting-requests/{id}` | Get one visible request | `200` |
| `GET` | `/api/v1/porting-requests?page=0&size=20` | List visible requests, newest first | `200` |
| `GET` | `/api/v1/phone-numbers/{phoneNumber}/status` | Original and current operator of a number | `200` |
| `GET` | `/actuator/health` | Health check (no header needed) | `200` |

### Example: the main flow

The examples use Bash (Git Bash on Windows).

```bash
# 1. Orange requests a Vodafone number
curl -i -X POST http://localhost:8080/api/v1/porting-requests \
  -H 'organization: orange' -H 'Content-Type: application/json' \
  -d '{"phoneNumber":"01000000001"}'

# 2. Vodafone accepts it (set ID to the id returned by step 1)
ID=1
curl -X POST http://localhost:8080/api/v1/porting-requests/$ID/accept \
  -H 'organization: vodafone'

# 3. The number now belongs to Orange
curl http://localhost:8080/api/v1/phone-numbers/01000000001/status \
  -H 'organization: orange'
```

Step 3 returns:

```json
{
  "phoneNumber": "01000000001",
  "originalOperator": "vodafone",
  "currentOperator": "orange",
  "ported": true,
  "hasPendingRequest": false
}
```

After a number is ported, the same request from the same operator fails with `SAME_OPERATOR`. To repeat an example, use another number or reset the data.

### List response

`page` is zero-based. `size` defaults to 20 and is limited to 100.

```json
{
  "content": [
    {
      "id": 1,
      "phoneNumber": "01000000001",
      "recipientOrganizationKey": "orange",
      "donorOrganizationKey": "vodafone",
      "status": "ACCEPTED",
      "requestedAt": "2026-12-30T10:00:00.000000Z",
      "resolvedAt": "2026-12-30T10:00:30.000000Z"
    }
  ],
  "page": {
    "size": 20,
    "number": 0,
    "totalElements": 1,
    "totalPages": 1
  }
}
```

### Errors

Errors are [Problem Details](https://www.rfc-editor.org/rfc/rfc9457) with an additional `code`. Validation errors also list the fields in `errors`.

```json
{
  "detail": "Porting request 1 is already ACCEPTED; only PENDING requests can be accepted or rejected",
  "status": 409,
  "title": "Conflict",
  "code": "INVALID_REQUEST_STATE"
}
```

| Status | `code` | When |
|---|---|---|
| `400` | `VALIDATION_FAILED` | The phone number is missing or badly formed |
| `400` | `UNKNOWN_FIELD` | The body has an unknown field |
| `400` | `MALFORMED_REQUEST` | The body cannot be read |
| `400` | `TYPE_MISMATCH` | A parameter has the wrong type, for example a non-numeric id |
| `401` | `MISSING_ORGANIZATION_HEADER` | No `organization` header |
| `401` | `UNKNOWN_ORGANIZATION` | The header matches no operator |
| `403` | `OPERATOR_NOT_ALLOWED` | The caller is not the donor |
| `404` | `UNKNOWN_PHONE_NUMBER` | The number is in no operator's range |
| `404` | `PORTING_REQUEST_NOT_FOUND` | The request does not exist or is not visible to the caller |
| `404` | `NOT_FOUND` | Unknown URL |
| `405` | `METHOD_NOT_ALLOWED` | Wrong HTTP method |
| `409` | `PENDING_REQUEST_EXISTS` | The number already has a pending request |
| `409` | `INVALID_REQUEST_STATE` | The request is no longer pending |
| `409` | `CONCURRENT_MODIFICATION` | The request changed while it was being updated |
| `415` | `UNSUPPORTED_MEDIA_TYPE` | The body is not sent as JSON |
| `422` | `SAME_OPERATOR` | The recipient already holds the number |
| `500` | `INTERNAL_ERROR` | Unexpected error |

## Testing the application

Start the stack with `docker compose up -d --build`. The steps use numbers that the examples above do not. If you have run them before, reset the data first.

### Through the UI (http://localhost:4200)

1. Select **Orange** and open **New request**.
2. Type `123`. A validation message appears and **Submit** is disabled.
3. Enter `01000000002` and submit. The created request is shown.
4. Submit `01000000002` again. The server's "already has a pending porting request" error is shown.
5. Select **Vodafone**, open **Requests** and click **Accept** on that number. Its status becomes `ACCEPTED`.
6. Select **Etisalat**. The accepted request is listed, without action buttons.
7. **Timeout:** as **Orange**, submit `01000000003`. Wait about 2 minutes 40 seconds, then click **Refresh** on the Requests page. Its status is `CANCELED`.

Complete steps 3 to 5 within 2 minutes, or the request times out.

### With curl

**Main flow:** run the [example above](#example-the-main-flow).

**Invalid number:** expect `400 VALIDATION_FAILED`.

```bash
curl -i -X POST http://localhost:8080/api/v1/porting-requests \
  -H 'organization: orange' -H 'Content-Type: application/json' \
  -d '{"phoneNumber":"123"}'
```

**Duplicate:** run this twice. Expect `201`, then `409 PENDING_REQUEST_EXISTS`.

```bash
curl -i -X POST http://localhost:8080/api/v1/porting-requests \
  -H 'organization: orange' -H 'Content-Type: application/json' \
  -d '{"phoneNumber":"01000000004"}'
```

**Missing header:** expect `401 MISSING_ORGANIZATION_HEADER`.

```bash
curl -i http://localhost:8080/api/v1/porting-requests
```

**Timeout:** expect `"status":"CANCELED"`.

```bash
ID=$(curl -s -X POST http://localhost:8080/api/v1/porting-requests \
  -H 'organization: orange' -H 'Content-Type: application/json' \
  -d '{"phoneNumber":"01000000005"}' | sed 's/.*"id":\([0-9]*\).*/\1/')
sleep 160
curl http://localhost:8080/api/v1/porting-requests/$ID -H 'organization: orange'
```

## Project structure

Backend (`src/main/java/com/tgss/mnp`):

| Package | Contents |
|---|---|
| `controller` | REST endpoints and resolution of the `organization` header |
| `service` | Business rules and transactions |
| `repository` | Spring Data JPA repositories |
| `model` | JPA entities and the request status |
| `dto` | Request and response records |
| `mapper` | Entity to response conversion |
| `exception` | Domain exceptions and the global error handler |
| `config` | Application, web and CORS configuration |
| `scheduler` | The timeout job |
| `validation` | Custom validation constraints |

Frontend (`frontend`):

| Folder | Contents |
|---|---|
| `src/app/core` | API client, models, operator selection and the header interceptor |
| `src/app/pages/new-request` | The submit form |
| `src/app/pages/request-list` | The request table with accept, reject and paging |
| `nginx.conf`, `Dockerfile` | Production image that serves the UI and proxies `/api` |

## Design notes and known limitations

- The `organization` header is mock authentication: any caller can act as any operator.
- The one-pending-request rule is checked in the service, not by a database constraint, so two simultaneous submits for the same number could both pass.
- A request can stay `PENDING` for up to one job interval (30 seconds) past the 2 minutes, and the donor can still accept or reject it then.
- The request list always returns the newest first; a `sort` parameter is ignored.
- The timeout job cancels in bulk and increments each request's version, so an accept or reject that arrives at the same moment fails with `409`.
- The UI does not refresh on its own. Use **Refresh** to see a request that has timed out.
- Ids are Oracle identity values and may skip numbers, for example after a restart, because Oracle caches them.

## Branching and versioning

Development was done on `dev/initial`, merged into `master` and tagged `v1.0.0-dev`. Later fixes are released as new versions following [Semantic Versioning](https://semver.org): patch for fixes, minor for backward-compatible features, major for breaking changes. The first patch release is `v1.0.1-dev`.
