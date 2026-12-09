# Kindergarten API

Spring Boot backend for kindergarten child records and daily care tracking. It uses Java 21, PostgreSQL, and Flyway migrations.

## Run locally

Start PostgreSQL with `docker compose up -d db`, configure a strong random JWT signing key, and activate the `dev` profile to load the demo data:

```powershell
$bytes = New-Object byte[] 32
[Security.Cryptography.RandomNumberGenerator]::Fill($bytes)
$env:JWT_SECRET = [Convert]::ToBase64String($bytes)
$env:SPRING_PROFILES_ACTIVE = "dev"
.\mvnw.cmd spring-boot:run
```

`JWT_SECRET` is required and must be at least 32 bytes. Keep it private and use a stable secret across application instances. The checked-in test configuration uses a separate test-only key.

The development seeder runs only with the `dev` profile and creates one kindergarten, an admin, two teachers, two parents, two classes, four children, and sample meals, naps, and daily notes. It skips creating duplicate sample data if the demo admin already exists, but resets the password and status of all existing demo accounts to the configured demo values on each dev startup. It does not erase other existing data.

Demo accounts all use `KindergartenDemo123!` by default:

- `admin@demo.kindergarten.test`
- `anna.teacher@demo.kindergarten.test`
- `marko.teacher@demo.kindergarten.test`
- `mila.parent@demo.kindergarten.test`
- `ivan.parent@demo.kindergarten.test`

Set `DEMO_SEED_PASSWORD` before starting the app to choose a different demo password. This seeder and its default credentials are for local testing only; do not activate the `dev` profile in production.

## React frontend

The responsive React app lives in the separate `frontend` folder. Start the backend on port `8080`, then in another terminal run:

```powershell
cd frontend
npm install
npm run dev
```

Open the local URL printed by Vite (usually `http://localhost:5173`). The frontend proxies `/api` requests to `http://localhost:8080`. To use another backend address, copy `frontend/.env.example` to `frontend/.env` and set `VITE_API_PROXY_TARGET`.

The frontend includes sign-in, child lists, and daily meals, sleep, and notes. Access tokens are refreshed and rotated automatically when an API request returns `401`; tokens are kept for the current browser tab only.

## Authentication

Send credentials to `POST /api/auth/login` to receive a short-lived JWT access token and a 30-day refresh token. Send the refresh token to `POST /api/auth/refresh` to rotate it; the previous token is revoked. `POST /api/auth/logout` revokes the submitted refresh token. Only a hash of each refresh token is stored.

Use the access token on protected routes as `Authorization: Bearer <access-token>`.

## API routes

| Method | Route | Access |
|---|---|---|
| `GET` | `/api/children` | Admin: kindergarten children; teacher: assigned classes; parent: linked children |
| `POST` | `/api/children` | Admin or teacher assigned to the requested class |
| `PUT` | `/api/children/{childId}` | Admin or teacher assigned to the child's class |
| `GET` | `/api/children/{childId}/meals` | Authorized admin, assigned teacher, or linked parent |
| `POST` | `/api/children/{childId}/meals` | Admin or assigned teacher |
| `GET` | `/api/children/{childId}/sleep` | Authorized admin, assigned teacher, or linked parent |
| `POST` | `/api/children/{childId}/sleep` | Admin or assigned teacher |
| `POST` | `/api/children/{childId}/sleep/{sleepEntryId}/end` | Admin or assigned teacher |
| `GET` | `/api/children/{childId}/notes` | Authorized admin, assigned teacher, or linked parent |
| `POST` | `/api/children/{childId}/notes` | Admin or assigned teacher |

Requests are validated, and response DTOs are used instead of serializing persistence entities. Access checks are enforced by the backend and scoped to the user's kindergarten.
