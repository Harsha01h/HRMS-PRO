# HRMS Pro

HRMS Pro is an enterprise-ready HRMS foundation built as a modular monolith with a React 19 frontend and a Spring Boot 3 backend. This repository provides the authentication, RBAC, dashboard shell, reusable UI primitives, and backend module boundaries needed to expand into a full HR platform.

## Repository Structure

```text
.
|-- apps
|   |-- api   # Spring Boot 3 modular monolith
|   `-- web   # React 19 + TypeScript + Vite
`-- docker-compose.yml
```

## Tech Stack

- Frontend: React 19, TypeScript, Vite, TailwindCSS, Redux Toolkit, TanStack Query, React Hook Form, Zod, Framer Motion
- Backend: Java 21+, Spring Boot 3, Spring Security, Spring Data JPA, JWT, PostgreSQL, OpenAPI
- Infrastructure: Docker Compose for PostgreSQL

## Local Development

### 1. Start PostgreSQL

```bash
docker compose up -d
```

### 2. Configure the backend

Copy `apps/api/.env.example` into your preferred environment source and provide the values as environment variables if you want to override defaults.

### 3. Run the backend

If Maven is installed:

```bash
cd apps/api
mvn spring-boot:run
```

The API runs on `http://localhost:8080` and Swagger UI is available at `http://localhost:8080/swagger-ui.html`.

### 4. Configure and run the frontend

Copy `apps/web/.env.example` to `apps/web/.env.local`.

```bash
cd apps/web
npm install
npm run dev
```

The Vite app runs on `http://localhost:5173`.

## Seeded Users

The backend seeds one account for each role on startup:

- `superadmin@hrmspro.com` / `ChangeMe123!`
- `hradmin@hrmspro.com` / `ChangeMe123!`
- `manager@hrmspro.com` / `ChangeMe123!`
- `employee@hrmspro.com` / `ChangeMe123!`

## Production Notes

- Replace development JWT secrets before deployment.
- Move refresh tokens to secure HTTP-only cookies if the deployment model requires browser-based session hardening.
- Add Flyway or Liquibase migrations before shipping to production.
- Swap the local avatar/document storage strategy for S3-compatible object storage when the document module is introduced.

