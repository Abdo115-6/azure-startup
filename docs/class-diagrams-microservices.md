# Diagrammes de classes par microservice

Ces diagrammes complètent le diagramme global du [README](../README.md). Ils représentent les principaux composants présents dans le code. `BaseEntity` fournit `id`, `version`, les champs d'audit et le verrouillage optimiste aux entités JPA qui en héritent. Les liens en pointillés marqués **HTTP/Feign** traversent les frontières des services ; les références par identifiant ne sont pas des clés étrangères interservices.

## Auth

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

## Company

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

## Employee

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

## Partner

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

## Sales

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

## Accounting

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

## Analytics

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

`analytics-service` est stateless : il ne possède ni entité ni base et compose `OperationsDashboardResponse` à partir des trois clients Feign. Chaque source est marquée `AVAILABLE` ou `UNAVAILABLE` dans `sourceStatus`.

## Document AI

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

## Reservation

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

## Inventory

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

## Procurement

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

## Recruitment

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

## Notification

```mermaid
classDiagram
  RabbitMQ ..> NotificationConsumer : OrderConfirmedEvent
  NotificationConsumer --> NotificationEmailService
  NotificationConsumer --> NotificationRabbitTopology
  NotificationEmailService ..> SMTP
  NotificationHealthController --> NotificationEmailService
  class OrderConfirmedEvent { String eventId; String eventType; Long orderId; String customerEmail; String customerName; BigDecimal totalAmount; Instant occurredAt }
```

## Références externes

| Appelant              | Client                      | Cible                    | Usage                                                                                        |
| --------------------- | --------------------------- | ------------------------ | -------------------------------------------------------------------------------------------- |
| `sales-service`       | `PartnerClient`             | `partner-service`        | Valider le partenaire et enrichir les commandes                                              |
| `sales-service`       | `ProductClient`             | `sales-service` lui-même | Charger les produits via HTTP; ce n'est pas une frontière interservices                      |
| `procurement-service` | `PartnerClient`             | `partner-service`        | Valider le fournisseur avant création et enrichir `GET /api/procurement/orders/{id}/details` |
| `sales-service`       | Outbox + publisher RabbitMQ | `notification-service`   | Envoyer `OrderConfirmedEvent` après confirmation                                             |

Les autres services ne doivent pas être dessinés comme ayant des appels Feign ou événements distribués tant qu'un client/consommateur réel n'est pas ajouté.
