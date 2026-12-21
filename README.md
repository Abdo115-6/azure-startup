# SmartERP

**ERP microservices — Java 21 · Spring Boot 4.0.9 · Spring Cloud 2025.1.4**

SmartERP est une application web de gestion intégrée (ERP) construite avec **Java 21**, **Spring Boot**, **Spring Cloud** et une architecture de microservices. Elle centralise les opérations commerciales, administratives et financières : partenaires, ventes, employés, recrutement, achats, stocks, réservations, comptabilité, documents, notifications et pilotage par tableau de bord agrégé.

Le dépôt contient le backend complet : **17 modules Maven** — 13 services métier, la passerelle API, le serveur de découverte Eureka, le serveur de configuration et la bibliothèque partagée.

> Ce README est le document de référence pour l'évaluation **V0 → V6** : architecture globale, diagrammes de classes (global et par microservice), gestion des références distantes, prérequis, schémas de données, commandes de démarrage et preuves attendues pour chaque jalon.

## Sommaire

1. [Architecture globale](#1-architecture-globale)
2. [Vue technologique](#2-vue-technologique)
3. [Cas d'utilisation](#3-cas-dutilisation)
4. [Diagramme de classes global](#4-diagramme-de-classes-global)
5. [Diagrammes de classes par microservice](#5-diagrammes-de-classes-par-microservice)
6. [Gestion des références distantes](#6-gestion-des-références-distantes)
7. [Modules et services](#7-modules-et-services)
8. [Bases de données](#8-bases-de-données)
9. [Flux asynchrone : confirmation de commande](#9-flux-asynchrone--confirmation-de-commande)
10. [Prérequis](#10-prérequis)
11. [Démarrage et validation](#11-démarrage-et-validation)
12. [Collections Postman](#12-collections-postman)
13. [Couverture de la grille d'évaluation V0 → V6](#13-couverture-de-la-grille-dévaluation-v0--v6)
14. [Limites connues](#14-limites-connues)
15. [Documentation détaillée](#15-documentation-détaillée)

---

## 1. Architecture globale

SmartERP suit une architecture de microservices :

- **Point d'entrée unique** : `api-gateway` (port `8080`), qui route les requêtes HTTP vers les services avec des URI `lb://` (load-balanced via Eureka) et applique le CORS.
- **Découverte de services** : `discovery-server` (Eureka, port `8761`) enregistre toutes les instances et permet la résolution des noms de services.
- **Configuration centralisée** : `config-server` (port `8888`, profil `native`) sert les fichiers YAML de `backend/config-repo/`.
- **Une base par service** : chaque service persistant possède sa propre base logique PostgreSQL (instance unique en local, port hôte `5433`), créée et migrée par Flyway.
- **Communication synchrone** : OpenFeign entre `sales-service`, `procurement-service`, `partner-service` et `analytics-service`.
- **Communication asynchrone** : outbox transactionnelle dans `sales-service`, relayée par RabbitMQ vers `notification-service`, qui envoie les e-mails via SMTP (Mailpit en local).
- **Aucune clé étrangère inter-bases** : les liens entre services se font par identifiants scalaires, appels HTTP ou événements.

```mermaid
flowchart TB
    client["Client HTTP / Postman / Frontend"] -->|"HTTP :8080"| gateway["api-gateway<br/>Spring Cloud Gateway :8080"]

    subgraph platform["Services de plateforme"]
        eureka["discovery-server<br/>Eureka :8761"]
        config["config-server<br/>Spring Cloud Config :8888"]
        repo["backend/config-repo<br/>configuration native"]
        config -->|"lit les fichiers YAML"| repo
    end

    subgraph business["Microservices métier"]
        auth["auth-service :8081"]
        company["company-service :8082"]
        accounting["accounting-service :8085"]
        documentai["document-ai-service :8086"]
        notification["notification-service :8087"]
        recruitment["recruitment-service :8093"]
        employee["employee-service :8094"]
        procurement["procurement-service :8095"]
        inventory["inventory-service :8096"]
        reservation["reservation-service :8097"]
        partner["partner-service :8098"]
        sales["sales-service :8099"]
        analytics["analytics-service :8100"]
    end

    gateway -->|"HTTP lb://service-name"| business
    gateway -.->|"découverte"| eureka
    business -.->|"enregistrement"| eureka
    config -.->|"configuration au démarrage"| gateway
    config -.->|"configuration au démarrage"| business

    sales -->|"OpenFeign : PartnerClient"| partner
    procurement -->|"OpenFeign : PartnerClient"| partner
    sales -.->|"OpenFeign : ProductClient (appel interne)"| sales
    analytics -->|"OpenFeign : KPI ventes"| sales
    analytics -->|"OpenFeign : résumé comptable"| accounting
    analytics -->|"OpenFeign : articles en stock faible"| inventory

    sales -->|"Outbox transactionnelle"| mq[("RabbitMQ :5672<br/>exchange / queue durable / DLQ")]
    mq -->|"OrderConfirmedEvent"| notification
    notification -->|"SMTP :1025"| mailpit["Mailpit<br/>SMTP :1025 · UI :8025"]

    subgraph data["PostgreSQL :5433 — une base logique par service"]
        db_auth[("auth_db")]
        db_company[("company_db")]
        db_employee[("employee_db")]
        db_recruitment[("recruitment_db")]
        db_procurement[("procurement_db")]
        db_inventory[("inventory_db")]
        db_reservation[("reservation_db")]
        db_partner[("partner_db")]
        db_sales[("invoice_db")]
        db_accounting[("accounting_db")]
        db_document[("document_db")]
    end

    auth --> db_auth
    company --> db_company
    employee --> db_employee
    recruitment --> db_recruitment
    procurement --> db_procurement
    inventory --> db_inventory
    reservation --> db_reservation
    partner --> db_partner
    sales --> db_sales
    accounting --> db_accounting
    documentai --> db_document

    kafka["Kafka :9092 · Kafka UI :8090<br/>présent dans Docker Compose, non utilisé par le flux applicatif"]
    style kafka stroke-dasharray: 5 5
```

**Lecture du schéma :**

| Élément | Rôle |
| --- | --- |
| `api-gateway` | Seul point d'entrée HTTP ; routes `lb://` vers les 13 services métier, CORS pour `http://localhost:5173`. |
| `discovery-server` | Annuaire Eureka ; les services s'y enregistrent et le Gateway y résout les instances. |
| `config-server` | Sert `config-repo/application.yml` (configuration commune) et `config-repo/<service>.yml`. |
| `sales-service` | Produits, commandes, lignes, PDF, outbox de notification ; appelle `partner-service` (et son propre catalogue produit via `ProductClient`). |
| `procurement-service` | Commandes d'achat ; valide le fournisseur auprès de `partner-service` et enrichit le détail. |
| `analytics-service` | Agrège ventes, comptabilité et stock faible par OpenFeign, sans base ni accès direct aux bases des autres services. |
| `notification-service` | Consomme la file RabbitMQ et envoie l'e-mail de confirmation ; aucune base métier. |
| PostgreSQL | Une base par service persistant (11 bases), migrations Flyway. |
| RabbitMQ | Flux `order.confirmed` avec exchange direct, file durable, DLX et DLQ. |
| Kafka | Conteneur présent pour le développement, **aucun producteur/consommateur applicatif**. |

---

## 2. Vue technologique

| Couche | Technologie | Utilisation dans SmartERP |
| --- | --- | --- |
| Langage | Java 21 | Code des services et compatibilité LTS |
| Services | Spring Boot 4.0.9, Spring MVC | API REST indépendantes |
| Cloud | Spring Cloud 2025.1.4 | Gateway, Eureka, Config, OpenFeign, Resilience4j |
| Routage | Spring Cloud Gateway (WebFlux) | Point d'entrée HTTP, routes `lb://`, CORS |
| Découverte | Netflix Eureka | Enregistrement et résolution des services |
| Configuration | Spring Cloud Config (`native`) | Configuration centralisée depuis `backend/config-repo` |
| Appels synchrones | Spring Cloud OpenFeign | Clients typés entre services |
| Résilience | Resilience4j, Caffeine | Circuit Breaker, Retry, Bulkhead, RateLimiter, cache de lecture |
| Données | PostgreSQL 17, Spring Data JPA, Flyway | Une base par service, `ddl-auto: validate` |
| Événements | RabbitMQ 4.1 | Outbox transactionnelle, publisher confirms, DLQ |
| Notifications | SMTP, Mailpit | Envoi et consultation des e-mails en local |
| API / santé | Springdoc OpenAPI 3.0.3, Actuator | Swagger UI, `/actuator/health`, `info`, `metrics` |
| Tests | JUnit 5, Mockito, Maven Wrapper | Tests unitaires et d'intégration par module |
| Conteneurs | Docker Compose | PostgreSQL, RabbitMQ, Mailpit, Kafka, pgAdmin |
| CI | Azure Pipelines / GitHub Actions | `mvnw clean verify` + publication d'artefact |
| Gestion de projet | Scrum, Azure DevOps | Backlog, sprints, code et CI/CD |

---

## 3. Cas d'utilisation

Vue d'ensemble des acteurs et cas d'utilisation. L'authentification est un préalable fonctionnel pour tous les acteurs ; les autorisations fines restent à généraliser côté serveur (voir [Limites connues](#14-limites-connues)).

```mermaid
flowchart LR
  SalesManager[Sales Manager]
  HRManager[HR Manager]
  PartnerSupplier[Partner / Supplier]
  Administrator[Administrator]
  Accountant[Accountant]
  ProcurementManager[Procurement Manager]
  Candidate[Candidate]
  EmployeeActor[Employee]

  UCProducts([Manage Products])
  UCSalesOrders([Manage Sales Orders])
  UCConfirm([Confirm Sales Order])
  UCNotifications([Send Order Notifications])
  UCEmployees([Manage Employees])
  UCRecruitment([Manage Recruitment])
  UCPartners([Manage Partners])
  UCUsers([Manage Users])
  UCCompanies([Manage Companies])
  UCAuth([Authenticate])
  UCAccounting([Manage Accounting Entries])
  UCPurchaseOrders([Manage Purchase Orders])
  UCInventory([Manage Inventory])
  UCStockMovements([Track Stock Movements])
  UCApply([Submit Job Application])
  UCReservations([Manage Reservations])
  UCUpload([Upload Documents])
  UCDocumentStatus([Track Document Status])

  SalesManager --> UCProducts
  SalesManager --> UCSalesOrders
  SalesManager --> UCConfirm
  HRManager --> UCEmployees
  HRManager --> UCRecruitment
  PartnerSupplier --> UCPartners
  Administrator --> UCUsers
  Administrator --> UCCompanies
  Administrator --> UCPartners
  Accountant --> UCAccounting
  ProcurementManager --> UCPurchaseOrders
  ProcurementManager --> UCInventory
  Candidate --> UCApply
  EmployeeActor --> UCReservations
  EmployeeActor --> UCUpload
  EmployeeActor --> UCDocumentStatus

  SalesManager --> UCAuth
  HRManager --> UCAuth
  PartnerSupplier --> UCAuth
  Administrator --> UCAuth
  Accountant --> UCAuth
  ProcurementManager --> UCAuth
  Candidate --> UCAuth
  EmployeeActor --> UCAuth

  UCConfirm -. include .-> UCNotifications
  UCInventory -. include .-> UCStockMovements
```

La conception fonctionnelle détaillée (fiches de cas, diagrammes d'activité, sécurité, traitement IA cible) est dans [`docs/conception-smart-erp.md`](docs/conception-smart-erp.md).

---

## 4. Diagramme de classes global

Toutes les entités JPA héritent de `BaseEntity` (`id`, `version`, `createdAt`, `createdBy`, `updatedAt`, `updatedBy`). Les associations ci-dessous sont les relations ORM réelles, **à l'intérieur d'une même base**. Les identifiants de partenaires, fournisseurs et produits sont des valeurs scalaires : ils ne créent pas de clé étrangère entre bases de microservices.

```mermaid
classDiagram
direction LR

class BaseEntity {
  Long id
  Long version
  Instant createdAt
  String createdBy
  Instant updatedAt
  String updatedBy
}
class UserAccount {
  String email
  String displayName
  String passwordHash
  UserRole role
  boolean enabled
}
class Company {
  String name
  String taxIdentifier
  String industry
  boolean active
}
class Employee {
  String employeeNumber
  String firstName
  String lastName
  String email
  String phone
  String jobTitle
  String departmentName
  LocalDate hireDate
  EmploymentStatus status
}
class Partner {
  String name
  String email
  Integer state
}
class Product {
  String sku
  String name
  String description
  BigDecimal price
  Integer stockQuantity
}
class SalesOrder {
  Long partnerId
  String idempotencyKey
  Instant orderDate
  OrderStatus status
  BigDecimal totalAmount
}
class SalesOrderLine {
  Long productId
  Integer quantity
  BigDecimal unitPrice
  BigDecimal subtotal
}
class AccountingEntry {
  AccountingEntryType type
  String description
  BigDecimal amount
  String currency
  Long partnerId
  LocalDate entryDate
}
class DocumentRecord {
  String originalFileName
  String contentType
  String storageReference
  DocumentStatus status
  String extractedText
}
class Reservation {
  String resourceCode
  Long partnerId
  Instant startsAt
  Instant endsAt
  String notes
  ReservationStatus status
}
class StockItem {
  String sku
  String name
  String unit
  int quantityOnHand
  int reorderLevel
}
class StockMovement {
  StockMovementType type
  int quantityChange
  String reference
}
class PurchaseOrder {
  Long supplierPartnerId
  String currency
  LocalDate expectedDeliveryDate
  BigDecimal totalAmount
  PurchaseOrderStatus status
}
class PurchaseOrderLine {
  String productSku
  String description
  int quantity
  BigDecimal unitPrice
  BigDecimal lineTotal
}
class JobOpening {
  String title
  String departmentName
  String description
  String location
  EmploymentType employmentType
  JobStatus status
}
class JobApplication {
  String candidateName
  String candidateEmail
  String resumeReference
  ApplicationStatus status
}

BaseEntity <|-- UserAccount
BaseEntity <|-- Company
BaseEntity <|-- Employee
BaseEntity <|-- Partner
BaseEntity <|-- Product
BaseEntity <|-- SalesOrder
BaseEntity <|-- SalesOrderLine
BaseEntity <|-- AccountingEntry
BaseEntity <|-- DocumentRecord
BaseEntity <|-- Reservation
BaseEntity <|-- StockItem
BaseEntity <|-- StockMovement
BaseEntity <|-- PurchaseOrder
BaseEntity <|-- PurchaseOrderLine
BaseEntity <|-- JobOpening
BaseEntity <|-- JobApplication

SalesOrder "1" *-- "1..*" SalesOrderLine
PurchaseOrder "1" *-- "1..*" PurchaseOrderLine
JobOpening "1" <-- "0..*" JobApplication
StockItem "1" <-- "0..*" StockMovement
```

**Relations fonctionnelles qui ne sont pas des relations ORM :**

| Référence | Portée | Résolution |
| --- | --- | --- |
| `SalesOrder.partnerId` | `sales-service` → `partner-service` | Identifiant scalaire ; validé par `PartnerClient` (OpenFeign) à la création. |
| `SalesOrderLine.productId` | `sales-service` → `sales-service` | Identifiant scalaire ; le produit est dans la même base `invoice_db`. |
| `PurchaseOrder.supplierPartnerId` | `procurement-service` → `partner-service` | Identifiant scalaire ; validé par `PartnerClient` avant création, enrichi en consultation. |
| `AccountingEntry.partnerId` | `accounting-service` → `partner-service` | Identifiant scalaire, sans validation distante à ce jour. |
| `Reservation.partnerId` | `reservation-service` → `partner-service` | Identifiant scalaire, sans validation distante à ce jour. |
| `Employee.departmentName`, `JobOpening.departmentName` | Interne | Chaînes de caractères ; aucun agrégat `Department` n'est défini. |
| `OrderConfirmedEvent` | `sales-service` → `notification-service` | Événement JSON via RabbitMQ (outbox), sans couplage de bases. |

`analytics-service` est **stateless** : il ne possède ni entité ni base, et compose ses réponses à partir des API des autres services.

---

## 5. Diagrammes de classes par microservice

Convention : flèche pleine = dépendance (injection, appel) ; flèche pointillée = DTO, événement ou appel distant ; `BaseEntity` n'est pas répétée. Les liens marqués **HTTP/Feign** traversent les frontières des services. Les sources détaillées sont dans [`docs/class-diagrams-microservices.md`](docs/class-diagrams-microservices.md).

### 5.1 Auth — `auth-service` (8081, `auth_db`)

```mermaid
classDiagram
  AuthController --> AuthService
  AuthController ..> RegisterRequest
  AuthController ..> LoginRequest
  AuthService --> UserAccountRepository
  AuthService --> AuthMapper
  AuthService ..> PasswordEncoder
  AuthService ..> JwtService
  UserAccountRepository --> UserAccount
  AuthMapper ..> AuthResponse
  AuthService ..> UserRegisteredEvent : événement Spring local
  BaseEntity <|-- UserAccount
  class UserAccount { String email; String displayName; String passwordHash; UserRole role; boolean enabled }
  class UserRegisteredEvent { Long userId; String email; String displayName }
```

### 5.2 Company — `company-service` (8082, `company_db`)

```mermaid
classDiagram
  CompanyController --> CompanyService
  CompanyController ..> CreateCompanyRequest
  CompanyService --> CompanyRepository
  CompanyService --> CompanyMapper
  CompanyService --> CompanyPolicy
  CompanyRepository --> Company
  CompanyMapper ..> CompanyResponse
  CompanyService ..> CompanyCreatedEvent : événement Spring local
  BaseEntity <|-- Company
  class Company { String name; String taxIdentifier; String industry; boolean active }
  class CompanyCreatedEvent { Long companyId; String name; String taxIdentifier }
```

### 5.3 Employee — `employee-service` (8094, `employee_db`)

```mermaid
classDiagram
  EmployeeController --> EmployeeService
  EmployeeController ..> SaveEmployeeRequest
  EmployeeController ..> UpdateEmployeeStatusRequest
  EmployeeService --> EmployeeRepository
  EmployeeService --> EmployeeMapper
  EmployeeRepository --> Employee
  EmployeeMapper ..> EmployeeResponse
  BaseEntity <|-- Employee
  class Employee { String employeeNumber; String firstName; String lastName; String email; String phone; String jobTitle; String departmentName; LocalDate hireDate; EmploymentStatus status }
```

### 5.4 Partner — `partner-service` (8098, `partner_db`)

```mermaid
classDiagram
  PartnerController --> PartnerService
  PartnerService --> PartnerRepository
  PartnerService --> PartnerMapper
  PartnerController ..> PartnerDto
  PartnerMapper ..> PartnerDto
  PartnerRepository --> Partner
  BaseEntity <|-- Partner
  class Partner { String name; String email; Integer state }
```

### 5.5 Sales — `sales-service` (8099, `invoice_db`)

```mermaid
classDiagram
  SalesOrderController --> SalesOrderService
  ProductController --> ProductService
  ProductService --> ProductRepository
  ProductService --> ProductMapper
  ProductMapper ..> ProductDto
  SalesOrderService --> SalesOrderRepository
  SalesOrderService --> ResilientRemoteReads
  ResilientRemoteReads --> PartnerClient
  ResilientRemoteReads --> ProductClient
  PartnerClient ..> PartnerDto
  PartnerClient ..> PartnerService : HTTP/Feign via Eureka
  ProductClient ..> ProductDto
  ProductClient ..> SalesService : HTTP/Feign vers sales-service lui-même
  SalesOrderService --> SalesNotificationOutbox
  SalesNotificationOutbox ..> OrderConfirmedEvent
  SalesOutboxPublisher ..> RabbitMQ : publie l'outbox
  SalesOrderRepository --> SalesOrder
  SalesOrder "1" *-- "1..*" SalesOrderLine
  BaseEntity <|-- Product
  BaseEntity <|-- SalesOrder
  BaseEntity <|-- SalesOrderLine
  class Product { String sku; String name; String description; BigDecimal price; Integer stockQuantity }
  class SalesOrder { Long partnerId; String idempotencyKey; Instant orderDate; OrderStatus status; BigDecimal totalAmount }
  class SalesOrderLine { Long productId; Integer quantity; BigDecimal unitPrice; BigDecimal subtotal }
  class OrderConfirmedEvent { String eventId; String eventType; Long orderId; String customerEmail; String customerName; BigDecimal totalAmount; Instant occurredAt }
```

Points clés :

- `SalesOrderService.createOrder` valide le partenaire et le produit à distance (strict), puis crée la commande de façon **idempotente** (`idempotencyKey`).
- `getOrderDetail` est **tolérant** : les enrichissements distants passent par `ResilientRemoteReads` (Retry, Circuit Breaker, Bulkhead, RateLimiter, cache Caffeine) et deviennent `null` si une dépendance échoue.
- `confirmOrder` met à jour le statut et insère l'événement dans `sales_notification_outbox` dans la **même transaction**.

### 5.6 Accounting — `accounting-service` (8085, `accounting_db`)

```mermaid
classDiagram
  AccountingEntryController --> AccountingEntryService
  AccountingEntryController ..> CreateAccountingEntryRequest
  AccountingEntryService --> AccountingEntryRepository
  AccountingEntryRepository --> AccountingEntry
  AccountingEntryService ..> AccountingEntryResponse
  AccountingEntryService ..> AccountingSummaryResponse
  BaseEntity <|-- AccountingEntry
  class AccountingEntry { AccountingEntryType type; String description; BigDecimal amount; String currency; Long partnerId; LocalDate entryDate }
```

### 5.7 Analytics — `analytics-service` (8100, sans base)

```mermaid
classDiagram
  AnalyticsDashboardController --> AnalyticsDashboardService
  AnalyticsDashboardController ..> OperationsDashboardResponse
  AnalyticsDashboardService --> SalesDashboardClient
  AnalyticsDashboardService --> AccountingClient
  AnalyticsDashboardService --> InventoryClient
  AnalyticsDashboardService ..> OperationsDashboardResponse
  AnalyticsDashboardService ..> SalesMetrics
  AnalyticsDashboardService ..> AccountingMetrics
  AnalyticsDashboardService ..> StockItemMetric
  SalesDashboardClient ..> SalesMetrics : HTTP/Feign via Eureka
  AccountingClient ..> AccountingMetrics : HTTP/Feign via Eureka
  InventoryClient ..> StockItemMetric : HTTP/Feign via Eureka
  SalesDashboardClient ..> SalesService : GET /api/orders/dashboard
  AccountingClient ..> AccountingService : GET /api/accounting/summary?currency=...
  InventoryClient ..> InventoryService : GET /api/inventory/items/low-stock
  class OperationsDashboardResponse { Instant generatedAt; String currency; SalesMetrics sales; AccountingMetrics accounting; InventoryMetrics inventory; Map sourceStatus }
  class SalesMetrics { long totalOrders; long pendingOrders; long confirmedOrders; long cancelledOrders; BigDecimal totalAmount }
  class AccountingMetrics { String currency; BigDecimal payments; BigDecimal expenses }
  class StockItemMetric { Long id; String sku; String name; String unit; int quantityOnHand; int reorderLevel; boolean lowStock }
```

`AnalyticsDashboardService` appelle les trois sources l'une après l'autre, capture chaque échec et renseigne `sourceStatus` (`AVAILABLE` / `UNAVAILABLE`) ; une source en panne n'efface pas les résultats des autres. Endpoint : `GET /api/analytics/dashboard?currency=USD`.

### 5.8 Document AI — `document-ai-service` (8086, `document_db`)

```mermaid
classDiagram
  DocumentController --> DocumentService
  DocumentController ..> CreateDocumentRequest
  DocumentController ..> CompleteDocumentRequest
  DocumentService --> DocumentRepository
  DocumentRepository --> DocumentRecord
  DocumentService ..> DocumentResponse
  BaseEntity <|-- DocumentRecord
  class DocumentRecord { String originalFileName; String contentType; String storageReference; DocumentStatus status; String extractedText }
```

Le service enregistre le document et suit ses états (`RECEIVED`, `PROCESSING`, `PROCESSED`, `FAILED`) ; aucun moteur OCR/IA n'est branché à ce jour.

### 5.9 Reservation — `reservation-service` (8097, `reservation_db`)

```mermaid
classDiagram
  ReservationController --> ReservationService
  ReservationController ..> CreateReservationRequest
  ReservationService --> ReservationRepository
  ReservationRepository --> Reservation
  ReservationService ..> ReservationResponse
  ReservationService ..> ReservationCreatedEvent : événement Spring local
  BaseEntity <|-- Reservation
  class Reservation { String resourceCode; Long partnerId; Instant startsAt; Instant endsAt; String notes; ReservationStatus status }
```

### 5.10 Inventory — `inventory-service` (8096, `inventory_db`)

```mermaid
classDiagram
  InventoryController --> InventoryService
  InventoryService --> StockItemRepository
  InventoryService --> StockMovementRepository
  InventoryService --> InventoryMapper
  InventoryMapper ..> StockItemResponse
  InventoryMapper ..> StockMovementResponse
  StockItemRepository --> StockItem
  StockMovementRepository --> StockMovement
  StockItem "1" *-- "0..*" StockMovement
  BaseEntity <|-- StockItem
  BaseEntity <|-- StockMovement
  class StockItem { String sku; String name; String unit; int quantityOnHand; int reorderLevel }
  class StockMovement { StockMovementType type; int quantityChange; String reference }
```

### 5.11 Procurement — `procurement-service` (8095, `procurement_db`)

```mermaid
classDiagram
  ProcurementController --> ProcurementService
  ProcurementService --> PurchaseOrderRepository
  ProcurementService --> PurchaseOrderMapper
  ProcurementService --> PartnerClient
  PartnerClient ..> PartnerDto
  PartnerClient ..> PartnerService : HTTP/Feign via Eureka
  ProcurementService ..> PurchaseOrderDetailsResponse : consultation enrichie
  PurchaseOrderRepository --> PurchaseOrder
  PurchaseOrder "1" *-- "1..*" PurchaseOrderLine
  BaseEntity <|-- PurchaseOrder
  BaseEntity <|-- PurchaseOrderLine
  class PurchaseOrder { Long supplierPartnerId; String currency; LocalDate expectedDeliveryDate; BigDecimal totalAmount; PurchaseOrderStatus status }
  class PurchaseOrderLine { String productSku; String description; int quantity; BigDecimal unitPrice; BigDecimal lineTotal }
  class PartnerDto { Long id; String name; String email; Integer state }
```

### 5.12 Recruitment — `recruitment-service` (8093, `recruitment_db`)

```mermaid
classDiagram
  RecruitmentController --> RecruitmentService
  RecruitmentService --> JobOpeningRepository
  RecruitmentService --> JobApplicationRepository
  RecruitmentService --> RecruitmentMapper
  RecruitmentMapper ..> JobOpeningResponse
  RecruitmentMapper ..> JobApplicationResponse
  JobOpeningRepository --> JobOpening
  JobApplicationRepository --> JobApplication
  JobOpening "1" *-- "0..*" JobApplication
  BaseEntity <|-- JobOpening
  BaseEntity <|-- JobApplication
  class JobOpening { String title; String departmentName; String description; String location; EmploymentType employmentType; JobStatus status }
  class JobApplication { String candidateName; String candidateEmail; String resumeReference; ApplicationStatus status }
```

### 5.13 Notification — `notification-service` (8087, sans base)

```mermaid
classDiagram
  RabbitMQ ..> NotificationConsumer : OrderConfirmedEvent
  NotificationConsumer --> NotificationEmailService
  NotificationConsumer --> NotificationRabbitTopology
  NotificationEmailService ..> SMTP
  NotificationHealthController --> NotificationEmailService
  class OrderConfirmedEvent { String eventId; String eventType; Long orderId; String customerEmail; String customerName; BigDecimal totalAmount; Instant occurredAt }
```

---

## 6. Gestion des références distantes

Aucune base ne contient de clé étrangère vers une autre base. La cohérence est assurée à trois niveaux :

| Appelant | Client / mécanisme | Cible | Usage |
| --- | --- | --- | --- |
| `sales-service` | `PartnerClient` (OpenFeign via Eureka) | `partner-service` | Valider le partenaire (existe, actif) à la création ; enrichir le détail des commandes. |
| `sales-service` | `ProductClient` (OpenFeign) | `sales-service` lui-même | Charger le produit et son stock ; **ce n'est pas une frontière interservices**, l'override `PRODUCT_FEIGN_URL` permet de simuler une panne indépendante. |
| `procurement-service` | `PartnerClient` (OpenFeign via Eureka) | `partner-service` | Vérifier que le fournisseur existe et est actif avant création ; composer `GET /api/procurement/orders/{id}/details`. |
| `analytics-service` | `SalesDashboardClient`, `AccountingClient`, `InventoryClient` (OpenFeign via Eureka) | `sales-service`, `accounting-service`, `inventory-service` | Agréger les KPI dans `OperationsDashboardResponse`, sans lecture directe des bases. |
| `sales-service` | Outbox + publisher RabbitMQ | `notification-service` | Publier `OrderConfirmedEvent` après confirmation ; consommation et envoi d'e-mail. |
| `accounting-service`, `reservation-service` | Référence scalaire `partnerId` | `partner-service` | Simple identifiant stocké, sans appel distant ni FK. |

**Règles de cohérence appliquées :**

1. **Écriture stricte** : une création (`POST /api/orders/new`, `POST /api/procurement/orders`) échoue en `404`/`400`/`503` si la référence distante est invalide ou indisponible ; aucune donnée orpheline n'est écrite.
2. **Lecture tolérante** : les consultations enrichies (`GET /api/orders/{id}/detail`, détail d'achat, tableau de bord) restent disponibles avec les données locales si un service distant est en panne ; seuls les champs distants sont `null` ou le bloc est marqué `UNAVAILABLE`.
3. **Pas de cache pour valider** : le cache Caffeine ne sert qu'à la présentation, jamais à autoriser une création.
4. **Événements** : la publication RabbitMQ se fait après commit via l'outbox ; un doublon de livraison est absorbé côté consommateur par la déduplication de l'événement.
5. **Pas d'appel synchrone en cascade** : `notification-service` ne rappelle pas `sales-service` ; l'événement contient les données nécessaires (`customerEmail`, `customerName`, `totalAmount`).

---

## 7. Modules et services

Le réacteur Maven contient **17 modules** : 13 services métier, la passerelle API, Eureka, le serveur de configuration et la bibliothèque partagée.

| Module | Port local | Base de données | Responsabilité | Préfixes API principaux |
| --- | ---: | --- | --- | --- |
| `api-gateway` | 8080 | — | Entrée HTTP, CORS et routage vers les services | Toutes les routes métier |
| `discovery-server` | 8761 | — | Registre Eureka et découverte | Console Eureka |
| `config-server` | 8888 | — | Configuration centralisée depuis `config-repo` | API Spring Cloud Config |
| `auth-service` | 8081 | `auth_db` | Inscription, connexion et émission de JWT | `/api/auth/**` |
| `company-service` | 8082 | `company_db` | CRUD des sociétés | `/api/company/**` |
| `employee-service` | 8094 | `employee_db` | Dossiers employés, filtres et statut professionnel | `/api/employees/**` |
| `partner-service` | 8098 | `partner_db` | Clients et fournisseurs gérés comme partenaires | `/api/partners/**` |
| `sales-service` | 8099 | `invoice_db` | Produits, commandes et confirmation des ventes | `/api/sales/**`, `/api/orders/**` |
| `accounting-service` | 8085 | `accounting_db` | Écritures de paiement/dépense et résumé par devise | `/api/accounting/**` |
| `analytics-service` | 8100 | — | Tableau de bord agrégé ventes, comptabilité et alertes de stock | `/api/analytics/**` |
| `document-ai-service` | 8086 | `document_db` | Enregistrement des documents et état de traitement | `/api/documents/**` |
| `reservation-service` | 8097 | `reservation_db` | Réservations de ressources et annulations | `/api/reservations/**` |
| `inventory-service` | 8096 | `inventory_db` | Articles, mouvements et seuils de réapprovisionnement | `/api/inventory/**` |
| `procurement-service` | 8095 | `procurement_db` | Commandes d'achat et cycle de réception | `/api/procurement/orders/**` |
| `recruitment-service` | 8093 | `recruitment_db` | Offres d'emploi et candidatures | `/api/recruitment/**` |
| `notification-service` | 8087 | — | Consommation des confirmations de vente et e-mails | `/api/notifications/**` |
| `common-lib` | — | — | Entité d'audit, JWT et exceptions partagés | — |

Les numéros de port sont les valeurs locales par défaut ; `PORT`, `DB_HOST`, `DB_PORT`, `DB_USERNAME`, `DB_PASSWORD` et `EUREKA_URL` peuvent les remplacer selon la configuration du service. Les tables applicatives sont créées par Flyway et Hibernate est configuré en validation (`ddl-auto: validate`).

### Routes principales du Gateway (`api-gateway`)

| Route | URI | Prédicat `Path` |
| --- | --- | --- |
| `auth-service` | `lb://auth-service` | `/api/auth/**`, `/api/users/**`, `/api/roles/**` |
| `company-service` | `lb://company-service` | `/api/company/**`, `/api/departments/**` |
| `employee-service` | `lb://employee-service` | `/api/employees/**` |
| `recruitment-service` | `lb://recruitment-service` | `/api/recruitment/**` |
| `partner-service` | `lb://partner-service` | `/api/partners/**`, `/api/clients/**`, `/api/suppliers/**` |
| `sales-service` | `lb://sales-service` | `/api/sales/**`, `/api/orders/**`, `/api/invoices/**` |
| `notification-service` | `lb://notification-service` | `/api/notifications/**` |
| `accounting-service` | `lb://accounting-service` | `/api/accounting/**`, `/api/payments/**`, `/api/expenses/**`, `/api/reports/**` |
| `analytics-service` | `lb://analytics-service` | `/api/analytics/**` |
| `document-ai-service` | `lb://document-ai-service` | `/api/documents/**` |
| `reservation-service` | `lb://reservation-service` | `/api/reservations/**` |
| `inventory-service` | `lb://inventory-service` | `/api/inventory/**` |
| `procurement-service` | `lb://procurement-service` | `/api/procurement/**` |

> Certains alias historiques (`/api/departments/**`, `/api/suppliers/**`, `/api/invoices/**`, `/api/payments/**`, `/api/expenses/**`, `/api/reports/**`, `/api/users/**`, `/api/roles/**`) sont conservés dans le Gateway ; seuls les contrôleurs réellement présents dans les services répondent.

---

## 8. Bases de données

`infra/postgres/init.sql` crée une base logique par service persistant. Chaque schéma applicatif est créé/évolué par Flyway dans `backend/<service>/src/main/resources/db/migration/`. Les entités qui héritent de `BaseEntity` contiennent également `id`, `version`, `created_at`, `created_by`, `updated_at` et `updated_by`.

| Base | Tables Flyway principales | Règles / liens |
| --- | --- | --- |
| `auth_db` | `user_accounts` | E-mail unique insensible à la casse ; mot de passe haché ; rôles `USER` et `ADMIN`. |
| `company_db` | `companies` | Identifiant fiscal unique insensible à la casse. |
| `employee_db` | `employees` | Numéro et e-mail uniques ; statut d'emploi. |
| `partner_db` | `partners` | E-mail unique ; état actif/suspendu. |
| `invoice_db` | `products`, `sales_orders`, `sales_order_lines`, `sales_notification_outbox` | Lignes liées à la commande dans la même base ; références partenaires/produits par identifiant ; clé d'idempotence unique. |
| `accounting_db` | `accounting_entries` | Montant positif ; totaux calculés par devise et type. |
| `document_db` | `documents` | États `RECEIVED`, `PROCESSING`, `PROCESSED`, `FAILED`. |
| `reservation_db` | `reservations` | Intervalle valide et contrainte PostgreSQL contre les chevauchements sur une ressource. |
| `inventory_db` | `stock_items`, `stock_movements` | Quantité non négative ; mouvements liés aux articles dans la base du service. |
| `procurement_db` | `purchase_orders`, `purchase_order_lines` | Lignes liées à la commande ; fournisseur = identifiant sans FK interservice. |
| `recruitment_db` | `job_openings`, `job_applications` | Candidatures liées à une offre ; une candidature par e-mail et offre. |

`notification-service` et `analytics-service` n'ont pas de base métier. Les bases logiques sont isolées par nom mais utilisent le même serveur PostgreSQL et les mêmes identifiants locaux : **ce n'est pas une isolation par compte SQL dédié** (voir [Limites connues](#14-limites-connues)).

### 8.1 Infrastructure locale (`docker-compose.yml`)

| Composant | Port hôte | Utilisation |
| --- | ---: | --- |
| PostgreSQL 17 | 5433 | Bases séparées créées par `infra/postgres/init.sql` |
| Kafka 4 (KRaft) | 9092 | Broker disponible, **aucun producteur/consommateur applicatif** |
| Kafka UI | 8090 | Interface de développement Kafka |
| RabbitMQ Management | 5672, 15672 | Événements de confirmation et interface d'administration |
| Mailpit | 1025, 8025 | SMTP local et interface de consultation des e-mails |
| pgAdmin | 5050 | Administration PostgreSQL |

Eureka et Config Server sont des applications Spring distinctes et ne sont pas déclarées dans Docker Compose.

---

## 9. Flux asynchrone : confirmation de commande

```mermaid
sequenceDiagram
    autonumber
    actor Client as Client / Postman
    participant GW as api-gateway (8080)
    participant S as sales-service (8099)
    participant DB as invoice_db
    participant P as SalesOutboxPublisher
    participant MQ as RabbitMQ
    participant N as notification-service (8087)
    participant MP as Mailpit (SMTP 1025)

    Client->>GW: POST /api/orders/{id}/confirm
    GW->>S: lb://sales-service
    S->>DB: UPDATE sales_orders (status = CONFIRMED)
    S->>DB: INSERT sales_notification_outbox (même transaction)
    DB-->>S: COMMIT
    S-->>GW: 200 OK (id, status, totalAmount, notificationStatus = ACCEPTED)
    GW-->>Client: 200 OK

    loop Toutes les 2 s (outbox-poll-ms)
        P->>DB: SELECT ... WHERE status = 'PENDING' FOR UPDATE SKIP LOCKED
        P->>MQ: publish OrderConfirmedEvent (order.confirmed, persistent)
        MQ-->>P: publisher confirm (ack)
        P->>DB: UPDATE outbox SET status = 'PUBLISHED'
    end

    MQ->>N: OrderConfirmedEvent (smarterp.notifications.queue)
    N->>N: NotificationEmailService.sendOrderConfirmed(event)
    N->>MP: SMTP e-mail de confirmation
    MP-->>N: 250 OK
    N->>MQ: ack après succès SMTP
    Note over MQ,N: 3 tentatives puis rejet vers la DLQ<br/>smarterp.notifications.dlq
```

**Topologie RabbitMQ** (déclarée par le producteur et le consommateur) :

| Élément | Nom |
| --- | --- |
| Exchange direct durable | `smarterp.notifications.exchange` |
| File durable | `smarterp.notifications.queue` (routing key `order.confirmed`) |
| Dead-letter exchange | `smarterp.notifications.dlx` (routing key `order.confirmed.dead`) |
| Dead-letter queue | `smarterp.notifications.dlq` |
| Événement | `OrderConfirmedEvent` (`eventId`, `eventType`, `orderId`, `customerEmail`, `customerName`, `totalAmount`, `occurredAt`) |

Garanties : l'événement n'est publié qu'après le commit de la commande ; un échec RabbitMQ laisse la ligne `PENDING` avec un backoff exponentiel (max 60 s) ; le consommateur retente 3 fois puis rejette vers la DLQ ; la confirmation de commande reste dédupliquée (une seule notification par commande).

---

## 10. Prérequis

- JDK **21** sélectionné par `JAVA_HOME` et présent dans le `PATH`.
- Docker Desktop avec Docker Compose v2.
- Postman ou Newman pour les scénarios enregistrés.
- Ports disponibles : PostgreSQL `5433`, RabbitMQ `5672`/`15672`, Mailpit `1025`/`8025`, Eureka `8761`, Config Server `8888`, Gateway `8080`, et les ports des services du tableau ci-dessus.

---

## 11. Démarrage et validation

### 11.1 Infrastructure

Depuis la racine du dépôt :

```bash
docker compose up -d postgres rabbitmq mailpit
```

Kafka et Kafka UI peuvent être démarrés avec `docker compose up -d kafka kafka-ui`, mais le code actuel n'a pas de producteur ni de consommateur Kafka. Si PostgreSQL a déjà initialisé son volume avant l'ajout d'une base de service, `init.sql` ne sera pas rejoué automatiquement : créer alors la base manquante manuellement avant de lancer son service.

### 11.2 Compilation et tests

Depuis `backend/` :

```bash
./mvnw clean verify
```

Sous Windows : `mvnw.cmd clean verify`.

### 11.3 Lancement des services

Lancer chaque commande dans un terminal séparé, toujours depuis `backend/`. Démarrer **Eureka et Config Server en premier**, les services métier ensuite, puis le Gateway :

```bash
./mvnw -pl discovery-server spring-boot:run
./mvnw -pl config-server spring-boot:run
./mvnw -pl auth-service spring-boot:run
./mvnw -pl company-service spring-boot:run
./mvnw -pl employee-service spring-boot:run
./mvnw -pl partner-service spring-boot:run
./mvnw -pl sales-service spring-boot:run
./mvnw -pl accounting-service spring-boot:run
./mvnw -pl analytics-service spring-boot:run
./mvnw -pl document-ai-service spring-boot:run
./mvnw -pl reservation-service spring-boot:run
./mvnw -pl inventory-service spring-boot:run
./mvnw -pl procurement-service spring-boot:run
./mvnw -pl recruitment-service spring-boot:run
./mvnw -pl notification-service spring-boot:run
./mvnw -pl api-gateway spring-boot:run
```

Les imports Config Server des services sont optionnels (`optional:configserver:`). Si Config Server est absent, une application démarre avec ses valeurs locales ; vérifier ses logs et son enregistrement `UP` dans `http://localhost:8761` pour confirmer la configuration et la découverte.

### 11.4 Points de contrôle

| Contrôle | URL / commande |
| --- | --- |
| Console Eureka | `http://localhost:8761` — toutes les instances doivent être `UP` |
| Config Server | `http://localhost:8888/<nom-service>/default` (ex. `/sales-service/default`) |
| Gateway | `http://localhost:8080/api/...` — tout le trafic doit passer par `8080` |
| Santé d'un service | `http://localhost:<port>/actuator/health` |
| Swagger UI | `http://localhost:<port>/swagger-ui.html` (services équipés de Springdoc) |
| RabbitMQ | `http://localhost:15672` — exchange, file, DLQ, messages |
| Mailpit | `http://localhost:8025` — e-mails de confirmation |
| Kafka UI | `http://localhost:8090` (non utilisé par le flux applicatif) |

---

## 12. Collections Postman

Importer `postman/SmartERP-Local.postman_environment.json`, puis les collections suivantes. Exécuter les requêtes séquentiellement quand une requête crée un identifiant réutilisé ensuite.

| Collection | Couverture |
| --- | --- |
| `postman/SmartERP-All-Services.postman_collection.json` | Parcours smoke des services auth, partenaire/société, employé/recrutement, inventaire/achats, comptabilité/documents/réservations, ventes et notifications. |
| `postman/SmartERP-Jalon5.postman_collection.json` | Commande confirmée, erreurs métier, RabbitMQ et Mailpit. |
| `postman/SmartERP-Jalon6.postman_collection.json` | Idempotence, lecture enrichie, erreurs et scénarios de résilience décrits dans `docs/jalon-6/DEMONSTRATION.md`. |

Les collections contiennent des assertions Postman, mais elles ne constituent pas une preuve d'exécution tant que les services ne sont pas démarrés et que l'onglet **Test Results** n'est pas vérifié. Les réponses attendues (non exécutées) sont dans `postman/REPONSES_ATTENDUES.md`.

Avec Newman :

```bash
newman run postman/SmartERP-All-Services.postman_collection.json -e postman/SmartERP-Local.postman_environment.json
```

Les migrations Flyway restent la source de vérité pour le DDL. Les interfaces OpenAPI sont disponibles sous `/swagger-ui.html` pour les services qui configurent Springdoc.

---

## 13. Couverture de la grille d'évaluation V0 → V6

Grille de contrôle (1ʳᵉ évaluation) : **10 points, 1 point par élément**, barème 1 / 0,5 / 0 (réalisé conforme et fonctionnel / partiel / non réalisé).

| Jalon | Livrable attendu | Réalisé dans le dépôt | Preuve à fournir / comment vérifier |
| --- | --- | --- | --- |
| **V0 — Conception & documentation** | Schéma d'architecture globale, diagramme de classes par microservice expliquant la gestion des références distantes, `README.md` exhaustif (prérequis, schéma, instructions). | Architecture globale (section 1), diagrammes de classes par service (section 5), diagramme global (section 4), gestion des références distantes (section 6), prérequis/démarrage/BDD (sections 7 à 11). | Vérifier le rendu des diagrammes Mermaid sur GitHub et présenter les références externes de la section 6. |
| **V1 — Architecture en couches, isolation des bases, validation/mapping DTO** | Couches `Entity → Repository → Service → Controller`, `Database per Service`, validation et mapping DTO des requêtes entrantes. | Couches présentes dans les 13 services ; 11 bases logiques séparées avec Flyway ; DTO validés (`@Valid`, Bean Validation) ; mappers dans partner, sales, company, employee, inventory, procurement, recruitment ; `BaseEntity` partagée. | Exécuter `mvnw clean verify` ; ouvrir `infra/postgres/init.sql` et les migrations ; montrer un `@Valid` et une réponse 400. |
| **V1 — CRUD autonomes validés par Postman** | Opérations CRUD pleinement opérationnelles, validées uniquement au moyen d'une collection Postman structurée et pré-enregistrée (scénarios de test sauvegardés). | Collection `SmartERP-All-Services` + environnement local + assertions ; collections Jalon 5 et Jalon 6. | Lancer les services, exécuter la collection, capturer l'onglet **Test Results** vert. |
| **V2 — Service Discovery** | Enregistrement dynamique et effectif de toutes les instances dans Eureka Server, nommage cohérent, statut `UP`. | `discovery-server` (`@EnableEurekaServer`) ; chaque service déclare `spring.application.name` et `eureka.client.service-url`. | Capture de `http://localhost:8761` avec toutes les instances `UP` + logs d'enregistrement. |
| **V3 — Gateway & routage** | Routage dynamique via l'API Gateway ou statique avec équilibrage de charge (`Load Balancing`), validé par des requêtes Postman pré-enregistrées. | `api-gateway` : 13 routes `lb://`, CORS, découverte Eureka. | Exécuter les requêtes Postman via `http://localhost:8080` (pas les ports directs) et capturer les réponses. |
| **V3 — Config Server** | Configurations externalisées et effectivement chargées depuis le Config Server ; fichiers et noms cohérents avec les services. | `config-server` en profil `native` ; `config-repo/application.yml` + un fichier par service ; `sales-service.yml` porte la configuration Resilience4j. | Démarrer Config Server + un service, appeler `/actuator/env` (ou lire le log « Located property source ») et modifier une valeur du `config-repo` pour prouver le chargement. |
| **V4 — Clients OpenFeign typés** | Clients Feign fortement typés avec DTO dédiés, validation préalable des références distantes et cohérence lors des créations inter-services. | `PartnerClient` (sales, procurement), `ProductClient` (sales), `SalesDashboardClient` / `AccountingClient` / `InventoryClient` (analytics) ; DTO `PartnerDto`, `ProductDto`, métriques ; validation stricte à la création, 404/400/503. | Postman : création valide, partenaire inexistant (404), partenaire suspendu (400), stock insuffisant (400), dépendance indisponible (503). |
| **V4 — Agrégation & consultation enrichie** | Endpoints de consultation retournant un DTO composé (données agrégées depuis d'autres services via Feign), validés par les requêtes Postman. | `GET /api/analytics/dashboard?currency=USD` (ventes + comptabilité + stock) ; `GET /api/orders/{id}/detail` (partenaire + produit + commande) ; `GET /api/procurement/orders/{id}/details` (fournisseur + lignes). | Postman : réponse nominale avec les blocs distants renseignés, puis source coupée → `UNAVAILABLE`/`null` sans erreur 500. |
| **V5 — Broker & notification** | Broker de messages (RabbitMQ/Kafka) et service de notification des opérations ; implémentation conforme `Publisher` et `Consumer`. | Outbox `sales_notification_outbox`, `SalesOutboxPublisher`, topologie RabbitMQ (exchange, file durable, DLX, DLQ), `NotificationConsumer` (`@RabbitListener`), `NotificationEmailService` (SMTP). | Capture de l'exchange/file RabbitMQ et logs publisher/consumer. Kafka est présent mais non utilisé par l'application. |
| **V5 — Cycle complet** | Démonstration du cycle : déclenchement de l'événement métier → broker → consommation → confirmation de réception / envoi du mail. | Confirmation de commande → e-mail dans Mailpit, visible dans l'UI et via l'API Mailpit. | `POST /api/orders/{id}/confirm` via Gateway, puis captures RabbitMQ et Mailpit, et message dans la DLQ après arrêt du consommateur / échec SMTP. |
| **V6 — Résilience** | Circuit Breaker, Retry et timeout sur au moins 2 appels Feign (cache Caffeine optionnel). | `ResilientRemoteReads` protège `PartnerClient` et `ProductClient` (Retry, Circuit Breaker, Bulkhead, RateLimiter) ; cache Caffeine ; configuration dans `config-repo/sales-service.yml`. | Scénarios `docs/jalon-6/DEMONSTRATION.md` : panne partenaire (lecture depuis cache, création 503), panne produit via `PRODUCT_FEIGN_URL`, reprise après retour du service. |
| **V6 — Gestion centralisée des erreurs** | Gestion centralisée des erreurs (`ControllerAdvice`). | `SalesExceptionHandler` + `GlobalExceptionHandler` (`common-lib`) ; réponses `ProblemDetail` 400/404/409/503. | Postman : partenaire inexistant, suspendu, stock insuffisant, conflit d'idempotence, dépendance indisponible ; vérifier le format `ProblemDetail`. |
| **V6 — Idempotence** | Idempotence des créations. | En-tête `idempotencyKey` + contrainte `UNIQUE` + verrou PostgreSQL `pg_advisory_xact_lock` dans `IdempotencyKeyLocker` ; même clé + même demande = même commande (201) ; même clé + contenu différent = 409. | Rejouer deux fois la même requête `POST /api/orders/new`, puis vérifier une seule ligne en base ; rejouer avec une quantité différente → 409. |

**État de validation :** les collections Postman et les tests automatisés sont enregistrés dans le dépôt, mais ils ne constituent pas un résultat d'exécution. Tant qu'un build/test et les scénarios distribués ne sont pas exécutés avec JDK 21 et l'infrastructure active, les critères runtime Eureka, Gateway, Config Server, Feign, RabbitMQ et Mailpit restent à démontrer (captures à l'appui).

---

## 14. Limites connues

- Le diagramme de cas d'utilisation exprime les rôles métier souhaités ; il ne garantit pas que chaque rôle ou chaque route soit protégé par une autorisation applicative.
- Les bases sont séparées logiquement mais partagent le même serveur PostgreSQL et les mêmes identifiants locaux ; ce n'est pas une isolation par compte SQL dédié.
- Le Gateway conserve certains alias historiques (`/api/departments/**`, `/api/suppliers/**`, `/api/invoices/**`, `/api/payments/**`, `/api/expenses/**`, `/api/reports/**`, `/api/users/**`, `/api/roles/**`) pour lesquels aucun contrôleur correspondant n'a été vérifié.
- `inventory-service` et le stock de `Product` dans `sales-service` sont deux modèles distincts, sans synchronisation implémentée.
- La réception d'une commande d'achat ne crée pas encore de mouvement de stock.
- Le passage d'une candidature à `HIRED` ne crée pas automatiquement un employé.
- `document-ai-service` suit les états du document et accepte le texte extrait ; aucun moteur OCR/IA n'est actuellement relié à ce flux.
- `accounting-service` stocke des écritures typées et calcule les totaux par devise ; il n'implémente pas encore un grand livre comptable complet.
- `ProductClient` de `sales-service` cible `sales-service` lui-même ; l'override `PRODUCT_FEIGN_URL` permet de démontrer une panne produit indépendante.
- Kafka est démarré par Docker Compose mais n'est utilisé par aucun producteur/consommateur applicatif.
- `config-repo` ne contient de configuration réellement spécifique que pour `sales-service` ; les autres fichiers sont des emplacements à compléter.
- La configuration de résilience (Resilience4j) est chargée depuis `config-repo/sales-service.yml` : le Config Server doit être démarré (ou les valeurs reportées localement) pour la démonstration V6.
- Le frontend React (`http://localhost:5173`) est prévu par le rapport mais n'est pas présent dans ce dépôt : le CORS du Gateway est déjà configuré pour cette origine.

---

## 15. Documentation détaillée

| Document | Contenu |
| --- | --- |
| [`docs/architecture-technologies.md`](docs/architecture-technologies.md) | Vue technologique et flux de communication détaillés. |
| [`docs/class-diagrams-microservices.md`](docs/class-diagrams-microservices.md) | Diagrammes de classes par microservice et tableau des références externes. |
| [`docs/conception-smart-erp.md`](docs/conception-smart-erp.md) | Conception fonctionnelle : acteurs, cas d'utilisation, activité, contrat d'analytics, cible IA documentaire. |
| [`docs/jalon-6/IMPLEMENTATION.md`](docs/jalon-6/IMPLEMENTATION.md) | Correspondance V6 : Feign, résilience, cache, erreurs, idempotence. |
| [`docs/jalon-6/DEMONSTRATION.md`](docs/jalon-6/DEMONSTRATION.md) | Plan de démonstration V6 (scénarios, commandes, résultats attendus). |
| [`docs/jalon-6/VALIDATION.md`](docs/jalon-6/VALIDATION.md) | Points de contrôle et limites de validation. |
| [`docs/VERIFICATION.md`](docs/VERIFICATION.md) | Vérifications statiques et procédure de contrôle après extraction. |
| [`postman/REPONSES_ATTENDUES.md`](postman/REPONSES_ATTENDUES.md) | Requêtes et réponses attendues (non exécutées) pour le jalon 5. |
| [`docs/rapport_extrait.txt`](docs/rapport_extrait.txt) · [`docs/SmartERP - Rapport de projet.pdf`](docs/SmartERP%20-%20Rapport%20de%20projet.pdf) | Rapport de projet (contexte, besoins, Scrum, plan de recette). |
