# SmartERP

SmartERP est un ERP construit avec **Java 21**, **Spring Boot**, **Spring Cloud** et une architecture de microservices. Le projet couvre les partenaires, les ventes, les employés, le recrutement, les achats, les stocks, les réservations, la comptabilité et le suivi de documents.

Ce README décrit l'état du code et de la configuration du dépôt. Les diagrammes Mermaid sont rendus directement par GitHub.

## Modules et services

Le réacteur Maven contient **16 modules** : 12 services métier, la passerelle API, Eureka, le serveur de configuration et la bibliothèque partagée.

| Module | Port local | Base de données | Responsabilité | Préfixes API principaux |
|---|---:|---|---|---|
| `api-gateway` | 8080 | — | Entrée HTTP, CORS et routage vers les services | Toutes les routes métier |
| `discovery-server` | 8761 | — | Registre Eureka et découverte | Console Eureka |
| `config-server` | 8888 | — | Configuration centralisée depuis `config-repo` | API Spring Cloud Config |
| `auth-service` | 8081 | `auth_db` | Inscription, connexion et émission de JWT | `/api/auth/**` |
| `company-service` | 8082 | `company_db` | Création et consultation des sociétés | `/api/company/**` |
| `employee-service` | 8094 | `employee_db` | Dossiers employés, filtres et statut professionnel | `/api/employees/**` |
| `partner-service` | 8098 | `partner_db` | Clients et fournisseurs gérés comme partenaires | `/api/partners/**` |
| `sales-service` | 8099 | `invoice_db` | Produits, commandes et confirmation des ventes | `/api/sales/**`, `/api/orders/**` |
| `accounting-service` | 8085 | `accounting_db` | Écritures de paiement/dépense et résumé par devise | `/api/accounting/**` |
| `document-ai-service` | 8086 | `document_db` | Enregistrement des documents et état de traitement | `/api/documents/**` |
| `reservation-service` | 8097 | `reservation_db` | Réservations de ressources et annulations | `/api/reservations/**` |
| `inventory-service` | 8096 | `inventory_db` | Articles, mouvements et seuils de réapprovisionnement | `/api/inventory/**` |
| `procurement-service` | 8095 | `procurement_db` | Commandes d'achat et cycle de réception | `/api/procurement/orders/**` |
| `recruitment-service` | 8093 | `recruitment_db` | Offres d'emploi et candidatures | `/api/recruitment/**` |
| `notification-service` | 8087 | — | Consommation des confirmations de vente et e-mails | `/api/notifications/**` |
| `common-lib` | — | — | Entité d'audit, JWT et exceptions partagés | — |

Les numéros de port sont les valeurs locales par défaut ; `PORT`, `DB_HOST`, `DB_PORT`, `DB_USERNAME`, `DB_PASSWORD` et `EUREKA_URL` peuvent les remplacer selon la configuration du service. Les tables applicatives sont créées par Flyway et Hibernate est configuré en validation (`ddl-auto: validate`).

## Cas d'utilisation

Ce diagramme reprend les acteurs et cas d'utilisation de la vue fournie. L'authentification est indiquée comme préalable fonctionnel souhaité ; les contrôleurs ne sont pas tous protégés par une configuration de sécurité HTTP dans le code inspecté.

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

## Diagramme de classes

Toutes les entités JPA héritent de `BaseEntity` (`id`, `version`, `createdAt`, `createdBy`, `updatedAt`, `updatedBy`). Les associations ci-dessous indiquent les relations ORM réelles. Les identifiants de partenaires, fournisseurs et produits sont généralement des valeurs scalaires ; ils ne créent pas de clés étrangères entre bases de microservices.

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

**Relations fonctionnelles qui ne sont pas des relations ORM :** `SalesOrder.partnerId` référence un partenaire par identifiant ; `SalesOrderLine.productId` référence un produit par identifiant ; `PurchaseOrder.supplierPartnerId` référence un partenaire fournisseur par identifiant. `Employee.departmentName` et `JobOpening.departmentName` sont des chaînes de caractères : aucun agrégat `Department` n'est encore défini.

## Architecture d'exécution

```mermaid
flowchart TB
  Client[Frontend / client HTTP] -->|HTTP :8080| Gateway[API Gateway<br/>Spring Cloud Gateway]

  subgraph Platform[Services de plateforme]
    Eureka[Eureka Discovery<br/>:8761]
    Config[Config Server<br/>:8888]
  end

  subgraph Business[Microservices métier]
    Auth[Auth<br/>:8081]
    Company[Company<br/>:8082]
    Recruitment[Recruitment<br/>:8093]
    Employee[Employee<br/>:8094]
    Procurement[Procurement<br/>:8095]
    Inventory[Inventory<br/>:8096]
    Reservation[Reservation<br/>:8097]
    Partner[Partner<br/>:8098]
    Sales[Sales<br/>:8099]
    Accounting[Accounting<br/>:8085]
    DocumentAI[Document AI<br/>:8086]
    Notification[Notification<br/>:8087]
  end

  Gateway --> Auth
  Gateway --> Company
  Gateway --> Recruitment
  Gateway --> Employee
  Gateway --> Procurement
  Gateway --> Inventory
  Gateway --> Reservation
  Gateway --> Partner
  Gateway --> Sales
  Gateway --> Accounting
  Gateway --> DocumentAI
  Gateway --> Notification

  Gateway -. découverte de services .-> Eureka
  Auth -. enregistrement .-> Eureka
  Company -. enregistrement .-> Eureka
  Employee -. enregistrement .-> Eureka
  Recruitment -. enregistrement .-> Eureka
  Partner -. enregistrement .-> Eureka
  Sales -. enregistrement .-> Eureka
  Gateway -. configuration .-> Config
  Auth -. configuration .-> Config
  Company -. configuration .-> Config
  Employee -. configuration .-> Config
  Recruitment -. configuration .-> Config

  Sales -->|Feign : lecture partenaire| Partner
  Sales -->|Outbox transactionnelle| RabbitMQ[RabbitMQ]
  RabbitMQ -->|OrderConfirmedEvent| Notification
  Notification -->|SMTP| Mailpit[Mailpit :1025<br/>UI :8025]

  subgraph Data[PostgreSQL :5433 - base dédiée par service]
    AuthDB[(auth_db)]
    CompanyDB[(company_db)]
    EmployeeDB[(employee_db)]
    RecruitmentDB[(recruitment_db)]
    ProcurementDB[(procurement_db)]
    InventoryDB[(inventory_db)]
    ReservationDB[(reservation_db)]
    PartnerDB[(partner_db)]
    SalesDB[(invoice_db)]
    AccountingDB[(accounting_db)]
    DocumentDB[(document_db)]
  end

  Auth --> AuthDB
  Company --> CompanyDB
  Employee --> EmployeeDB
  Recruitment --> RecruitmentDB
  Procurement --> ProcurementDB
  Inventory --> InventoryDB
  Reservation --> ReservationDB
  Partner --> PartnerDB
  Sales --> SalesDB
  Accounting --> AccountingDB
  DocumentAI --> DocumentDB
```

Le flux distribué implémenté est la confirmation d'une commande : `sales-service` enregistre l'événement dans son outbox, le publieur l'envoie à RabbitMQ, puis `notification-service` le consomme et envoie un e-mail. `sales-service` utilise également Feign pour lire un partenaire dans `partner-service`. Les événements Spring publiés par certains autres services sont locaux au processus et ne constituent pas actuellement des messages interservices.

## Infrastructure locale

`docker-compose.yml` démarre l'infrastructure de développement ; les applications Java sont lancées séparément.

| Composant | Port hôte | Utilisation |
|---|---:|---|
| PostgreSQL 17 | 5433 | Bases séparées créées par `infra/postgres/init.sql` |
| Kafka 4 (KRaft) | 9092 | Broker disponible, mais aucun producteur/consommateur applicatif trouvé |
| Kafka UI | 8090 | Interface de développement Kafka |
| RabbitMQ Management | 5672, 15672 | Événements de confirmation et interface d'administration |
| Mailpit | 1025, 8025 | SMTP local et interface de consultation des e-mails |
| pgAdmin | 5050 | Administration PostgreSQL |

Eureka et Config Server sont des applications Spring distinctes et ne sont pas déclarées dans Docker Compose.

## Limites de l'état actuel

- Le diagramme de cas d'utilisation exprime les rôles métier souhaités. Il ne garantit pas que chaque rôle ou chaque route soit protégé par une autorisation applicative.
- Le Gateway conserve certains alias historiques (`/api/departments/**`, `/api/suppliers/**`, `/api/invoices/**`, `/api/payments/**`, `/api/expenses/**`, `/api/reports/**`, `/api/users/**`, `/api/roles/**`) pour lesquels aucun contrôleur correspondant n'a été vérifié.
- `inventory-service` et le stock de `Product` dans `sales-service` sont deux modèles distincts, sans synchronisation implémentée.
- La réception d'une commande d'achat ne crée pas encore de mouvement de stock.
- Le passage d'une candidature à `HIRED` ne crée pas automatiquement un employé.
- `document-ai-service` suit les états du document et accepte le texte extrait ; aucun moteur OCR/IA n'est actuellement relié à ce flux.
- `accounting-service` stocke des écritures typées et calcule les totaux par devise ; il n'implémente pas encore un grand livre comptable complet.

## Lancer l'infrastructure locale

Depuis la racine du dépôt :

```bash
docker compose up -d
```

Pour valider la structure Maven depuis `backend/` :

```bash
./mvnw validate
```

Le projet cible Java 21. Les migrations Flyway de chaque service se trouvent dans `backend/<service>/src/main/resources/db/migration/`.