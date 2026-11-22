# SmartERP

Mini-ERP intelligent — Spring Boot microservices, React, PostgreSQL, Kafka, Eureka, Spring Cloud Gateway.
Requirements: `../SmartERP_Cahier_exigences_architecture.pdf` (RF / RNF / RG / CA ids are used in code comments and Azure Boards tags).

## Stack
| Layer | Tech |
|---|---|
| Backend | Java 21, Spring Boot 4.0, Spring Cloud 2025.1 |
| Discovery / config / entry point | Eureka (`discovery-server`), Config Server (`config-server`), Spring Cloud Gateway (`api-gateway`) |
| Data | PostgreSQL 17, one database per service, Flyway migrations |
| Messaging | Kafka (local: Docker, Azure: Event Hubs Kafka endpoint) |
| API docs | springdoc OpenAPI (`/swagger-ui.html` on each service) |

## Services and ports
| Module | Port | Database | Gateway paths |
|---|---|---|---|
| discovery-server | 8761 | — | — |
| config-server | 8888 | — | — |
| api-gateway | 8080 | — | single entry point for the frontend |
| auth-service | 8081 | auth_db | `/api/auth/**`, `/api/users/**`, `/api/roles/**` |
| company-service | 8082 | company_db | `/api/company/**`, `/api/departments/**`, `/api/employees/**` |
| partner-service | 8083 | partner_db | `/api/partners/**`, `/api/clients/**`, `/api/suppliers/**` |
| sales-service | 8084 | invoice_db | `/api/sales/**`, `/api/orders/**`, `/api/invoices/**` |
| accounting-service | 8085 | accounting_db | `/api/accounting/**`, `/api/payments/**`, `/api/expenses/**`, `/api/reports/**` |
| document-ai-service | 8086 | document_db | `/api/documents/**` |

Dev tools: Kafka UI http://localhost:8090 · pgAdmin http://localhost:5050 (admin@smarterp.local / admin).

## Prerequisites
- JDK 21 — `winget install EclipseAdoptium.Temurin.21.JDK`
- Docker Desktop
- No Maven install needed (use `mvnw`)

## Run locally
```bash
# 1. infrastructure (Postgres with the 6 databases, Kafka)
docker compose up -d

# 2. build everything + run tests
cd backend
./mvnw clean verify            # Windows: mvnw.cmd clean verify

# 3. start in this order (each in its own terminal, or from IntelliJ)
./mvnw -pl discovery-server spring-boot:run
./mvnw -pl config-server    spring-boot:run
./mvnw -pl api-gateway      spring-boot:run
./mvnw -pl auth-service     spring-boot:run   # same for the other services
```
Check:
- Eureka dashboard http://localhost:8761 lists every started service
- `curl http://localhost:8080/api/auth/ping` → `{"service":"auth-service","status":"UP"}` (through the gateway)
- Swagger: http://localhost:8081/swagger-ui.html

## Project layout
```
backend/
  pom.xml               parent POM (versions, modules, Lombok + MapStruct processors)
  common-lib/           BaseEntity (audit columns), ProblemDetail error handler, JwtService
  config-repo/          shared config served by config-server (application.yml + <service>.yml)
  discovery-server/  config-server/  api-gateway/
  <x>-service/
    src/main/java/com/smarterp/<x>/
      controller/ service/ repository/ entity/ dto/ mapper/ event/ config/
    src/main/resources/application.yml
    src/main/resources/db/migration/V1__baseline.sql
infra/postgres/init.sql  creates the 6 databases
docker-compose.yml       local infrastructure
```

## Team conventions
- Branches: `main` (protected) ← `develop` ← `feature/US-<id>-short-name`, `bugfix/BUG-<id>`
- Commit messages reference the work item: `AB#123 add invoice tax calculation`
- Never edit an applied Flyway migration — add `V2__...sql`
- Entities extend `BaseEntity`; errors use `ResourceNotFoundException` / `BusinessException`
- Configuration values come from environment variables with local defaults (`${DB_HOST:localhost}`)

## TP4 - Communication synchrone OpenFeign

The TP4 scenario is implemented with the existing SmartERP services:

- `partner-service` exposes partner/client data through `GET /api/partners/{id}`.
- `sales-service` exposes product data through `GET /api/sales/products/{id}`.
- `sales-service` exposes order creation through `POST /api/orders/new` with the `idempotencyKey` header.
- Creation verifies the idempotency key, partner status, product stock, and calculates amounts from remote product prices.
- `GET /api/orders/{id}/detail` enriches the local order with partner and product information.
- Feign `404`, `503`, `-1`, and other HTTP errors are translated into explicit `404`, `503`, and `502` responses.
