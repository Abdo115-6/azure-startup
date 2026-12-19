# SmartERP

SmartERP est un ERP construit avec **Java 21**, **Spring Boot**, **Spring Cloud** et une architecture de microservices. Le projet couvre les partenaires, les ventes, les employés, le recrutement, les achats, les stocks, les réservations, la comptabilité, le suivi de documents et un tableau de bord opérationnel agrégé.

Ce README décrit l'état du code et de la configuration du dépôt. Les diagrammes Mermaid sont rendus directement par GitHub.

## Architecture technologique

La vue des technologies et des communications entre services est dans [docs/architecture-technologies.md](docs/architecture-technologies.md). La conception fonctionnelle, les cas d'utilisation et les diagrammes d'activité sont dans [docs/conception-smart-erp.md](docs/conception-smart-erp.md).

## Modules et services

Le réacteur Maven contient **17 modules** : 13 services métier, la passerelle API, Eureka, le serveur de configuration et la bibliothèque partagée.

| Module                 | Port local | Base de données  | Responsabilité                                                  | Préfixes API principaux           |
| ---------------------- | ---------: | ---------------- | --------------------------------------------------------------- | --------------------------------- |
| `api-gateway`          |       8080 | —                | Entrée HTTP, CORS et routage vers les services                  | Toutes les routes métier          |
| `discovery-server`     |       8761 | —                | Registre Eureka et découverte                                   | Console Eureka                    |
| `config-server`        |       8888 | —                | Configuration centralisée depuis `config-repo`                  | API Spring Cloud Config           |
| `auth-service`         |       8081 | `auth_db`        | Inscription, connexion et émission de JWT                       | `/api/auth/**`                    |
| `company-service`      |       8082 | `company_db`     | CRUD des sociétés                                               | `/api/company/**`                 |
| `employee-service`     |       8094 | `employee_db`    | Dossiers employés, filtres et statut professionnel              | `/api/employees/**`               |
| `partner-service`      |       8098 | `partner_db`     | Clients et fournisseurs gérés comme partenaires                 | `/api/partners/**`                |
| `sales-service`        |       8099 | `invoice_db`     | Produits, commandes et confirmation des ventes                  | `/api/sales/**`, `/api/orders/**` |
| `accounting-service`   |       8085 | `accounting_db`  | Écritures de paiement/dépense et résumé par devise              | `/api/accounting/**`              |
| `analytics-service`    |       8100 | —                | Tableau de bord agrégé ventes, comptabilité et alertes de stock | `/api/analytics/**`               |
| `document-ai-service`  |       8086 | `document_db`    | Enregistrement des documents et état de traitement              | `/api/documents/**`               |
| `reservation-service`  |       8097 | `reservation_db` | Réservations de ressources et annulations                       | `/api/reservations/**`            |
| `inventory-service`    |       8096 | `inventory_db`   | Articles, mouvements et seuils de réapprovisionnement           | `/api/inventory/**`               |
| `procurement-service`  |       8095 | `procurement_db` | Commandes d'achat et cycle de réception                         | `/api/procurement/orders/**`      |
| `recruitment-service`  |       8093 | `recruitment_db` | Offres d'emploi et candidatures                                 | `/api/recruitment/**`             |
| `notification-service` |       8087 | —                | Consommation des confirmations de vente et e-mails              | `/api/notifications/**`           |
| `common-lib`           |          — | —                | Entité d'audit, JWT et exceptions partagés                      | —                                 |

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

Les diagrammes détaillés, un par microservice métier, sont dans [docs/class-diagrams-microservices.md](docs/class-diagrams-microservices.md). Ils explicitent les couches présentes, les événements locaux/distribués et les appels distants.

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
    Analytics[Analytics<br/>:8100]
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
  Gateway --> Analytics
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
  Procurement -->|Feign : valider fournisseur / enrichir détail| Partner
  Sales -->|Feign : produit via sales-service lui-même| Sales
  Analytics -->|Feign : KPI des commandes| Sales
  Analytics -->|Feign : résumé par devise| Accounting
  Analytics -->|Feign : articles à réapprovisionner| Inventory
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

Le flux distribué implémenté est la confirmation d'une commande : `sales-service` enregistre l'événement dans son outbox, le publieur l'envoie à RabbitMQ, puis `notification-service` le consomme et envoie un e-mail. `sales-service` utilise Feign pour lire un partenaire et un produit ; le client produit cible actuellement `sales-service` lui-même. `procurement-service` appelle `partner-service` pour vérifier qu'un fournisseur existe et est actif avant de créer une commande, et pour composer l'endpoint de détail enrichi. Les événements Spring publiés par certains autres services restent locaux au processus.

## Infrastructure locale

`docker-compose.yml` démarre l'infrastructure de développement ; les applications Java sont lancées séparément.

| Composant           |   Port hôte | Utilisation                                                             |
| ------------------- | ----------: | ----------------------------------------------------------------------- |
| PostgreSQL 17       |        5433 | Bases séparées créées par `infra/postgres/init.sql`                     |
| Kafka 4 (KRaft)     |        9092 | Broker disponible, mais aucun producteur/consommateur applicatif trouvé |
| Kafka UI            |        8090 | Interface de développement Kafka                                        |
| RabbitMQ Management | 5672, 15672 | Événements de confirmation et interface d'administration                |
| Mailpit             |  1025, 8025 | SMTP local et interface de consultation des e-mails                     |
| pgAdmin             |        5050 | Administration PostgreSQL                                               |

Eureka et Config Server sont des applications Spring distinctes et ne sont pas déclarées dans Docker Compose.

## Schémas de données

`infra/postgres/init.sql` crée une base logique par service persistant. Chaque schéma applicatif est créé/évolué par Flyway dans `backend/<service>/src/main/resources/db/migration/`. Les entités qui héritent de `BaseEntity` contiennent également `id`, `version`, `created_at`, `created_by`, `updated_at` et `updated_by`.

| Base             | Tables Flyway principales                                                    | Règles / liens                                                                                 |
| ---------------- | ---------------------------------------------------------------------------- | ---------------------------------------------------------------------------------------------- |
| `auth_db`        | `user_accounts`                                                              | E-mail unique insensible à la casse; mot de passe haché; rôles `USER` et `ADMIN`.              |
| `company_db`     | `companies`                                                                  | Identifiant fiscal unique insensible à la casse.                                               |
| `employee_db`    | `employees`                                                                  | Numéro et e-mail uniques; statut d'emploi.                                                     |
| `partner_db`     | `partners`                                                                   | E-mail unique; état actif/suspendu.                                                            |
| `invoice_db`     | `products`, `sales_orders`, `sales_order_lines`, `sales_notification_outbox` | Lignes liées à la commande dans la même base; références partenaires/produits par identifiant. |
| `accounting_db`  | `accounting_entries`                                                         | Montant positif; les totaux sont calculés par devise et type.                                  |
| `document_db`    | `documents`                                                                  | États `RECEIVED`, `PROCESSING`, `PROCESSED`, `FAILED`.                                         |
| `reservation_db` | `reservations`                                                               | Intervalle valide et contrainte PostgreSQL contre les chevauchements sur une ressource.        |
| `inventory_db`   | `stock_items`, `stock_movements`                                             | Quantité non négative; mouvements liés aux articles dans la base du service.                   |
| `procurement_db` | `purchase_orders`, `purchase_order_lines`                                    | Lignes liées à la commande; le fournisseur est un identifiant sans FK interservice.            |
| `recruitment_db` | `job_openings`, `job_applications`                                           | Candidatures liées à une offre; une candidature par e-mail et offre.                           |

`notification-service` n'a pas de base métier : il consomme RabbitMQ et envoie des e-mails. Les bases logiques sont isolées par nom, mais utilisent le même serveur PostgreSQL et les identifiants locaux communs; ce n'est pas une isolation par compte SQL dédié.

## Prérequis

- JDK **21** sélectionné par `JAVA_HOME` et présent dans le `PATH`.
- Docker Desktop avec Docker Compose v2.
- Postman ou Newman pour les scénarios enregistrés.
- Ports disponibles : PostgreSQL `5433`, RabbitMQ `5672`/`15672`, Mailpit `1025`/`8025`, Eureka `8761`, Config Server `8888`, Gateway `8080`, et ports des services du tableau.

## Démarrage et validation

Depuis la racine du dépôt, démarrer les dépendances principales :

```bash
docker compose up -d postgres rabbitmq mailpit
```

Kafka et Kafka UI peuvent être démarrés avec `docker compose up -d kafka kafka-ui`, mais le code actuel n'a pas de producteur ni de consommateur Kafka. Si PostgreSQL a déjà initialisé son volume avant l'ajout d'une base de service, `init.sql` ne sera pas rejoué automatiquement : créer alors cette base manquante manuellement avant de lancer son service.

Depuis `backend/`, compiler et exécuter les tests avec Java 21 :

```bash
./mvnw clean verify
```

Sous Windows, utiliser `mvnw.cmd clean verify`. Lancer chaque commande ci-dessous dans un terminal séparé, toujours depuis `backend/`. Démarrer Eureka et Config Server en premier, les services métier ensuite, puis le Gateway :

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

Les imports Config Server des services sont optionnels. Si Config Server est absent, une application peut démarrer avec ses valeurs locales/par défaut ; vérifier ses logs et son enregistrement `UP` dans `http://localhost:8761` pour confirmer la configuration et la découverte.

Importer `postman/SmartERP-Local.postman_environment.json`, puis les collections suivantes. Exécuter les requêtes séquentiellement quand une requête crée un identifiant réutilisé ensuite :

| Collection                                              | Couverture                                                                                                                                                  |
| ------------------------------------------------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `postman/SmartERP-All-Services.postman_collection.json` | Parcours smoke des services auth, partenaire/société, employé/recrutement, inventaire/achats, comptabilité/documents/réservations, ventes et notifications. |
| `postman/SmartERP-Jalon5.postman_collection.json`       | Commande confirmée, erreurs métier, RabbitMQ et Mailpit.                                                                                                    |
| `postman/SmartERP-Jalon6.postman_collection.json`       | Idempotence, lecture enrichie, erreurs et scénarios de résilience décrits dans `docs/jalon-6/DEMONSTRATION.md`.                                             |

Les collections contiennent des assertions Postman, mais elles ne constituent pas une preuve d'exécution tant que les services ne sont pas démarrés et que l'onglet **Test Results** n'est pas vérifié. Pour Newman, après installation :

```bash
newman run postman/SmartERP-All-Services.postman_collection.json -e postman/SmartERP-Local.postman_environment.json
```

Les migrations Flyway restent la source de vérité pour le DDL. Les interfaces OpenAPI sont disponibles sous `/swagger-ui.html` pour les services qui configurent Springdoc.

## Couverture de la grille d'évaluation

| Phase / critère                            | État du dépôt                                                                                                                                                                                               | Preuve à fournir lors de l'évaluation                                                                                                                     |
| ------------------------------------------ | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | --------------------------------------------------------------------------------------------------------------------------------------------------------- |
| V0 — Architecture et classes par service   | Diagramme global dans ce README; diagrammes détaillés par service dans [docs/class-diagrams-microservices.md](docs/class-diagrams-microservices.md).                                                        | Vérifier les diagrammes rendus et présenter les références externes identifiées.                                                                          |
| V0 — README et schémas                     | Prérequis, commandes, ports, bases et tables Flyway sont documentés ci-dessus.                                                                                                                              | Suivre les commandes sur une machine JDK 21/Docker et comparer le démarrage aux versions installées.                                                      |
| V1 — Couches, validation et bases séparées | Les services Partner et Sales Product ont maintenant Controller/Service/Repository/Mapper; DTO validés et bases logiques dédiées.                                                                           | Exécuter `clean verify` avec JDK 21 et exécuter les assertions Postman. Les bases partagent toujours le même PostgreSQL et les mêmes identifiants locaux. |
| V2/V3 — Eureka, Gateway et Config Server   | Clients Eureka, routes Gateway `lb://` et imports/configurations Config Server présents.                                                                                                                    | Démarrer les services, capturer leurs états `UP`, vérifier la récupération de config distante et tester le routage via Gateway avec Postman.              |
| V4 — OpenFeign et agrégation               | Feign partenaire depuis Sales et Procurement; création d'achat vérifie un fournisseur actif; détail d'achat agrège les données du fournisseur. Sales ProductClient reste un appel HTTP vers Sales lui-même. | Exécuter les scénarios normaux, références invalides et indisponibilité de service dans Postman.                                                          |
| V5 — Broker et e-mail                      | Outbox RabbitMQ, publisher, consumer et SMTP Mailpit configurés; collection inclut le flux vente-notification. Kafka n'est pas consommé par l'application.                                                  | Confirmer une commande en environnement démarré, puis vérifier l'événement RabbitMQ et l'e-mail exact dans Mailpit.                                       |
| V6 — Résilience, erreurs et idempotence    | Retry/Circuit Breaker/timeouts existent pour deux clients Feign de Sales; gestionnaires d'erreurs et verrou idempotent présents; tests source disponibles.                                                  | Exécuter tests et scénarios de panne avec JDK 21 et services réellement actifs.                                                                           |

**État de validation :** les collections Postman et tests automatisés sont enregistrés, mais ils ne sont pas un résultat d'exécution. Tant qu'un build/test et les scénarios distribués ne sont pas exécutés avec JDK 21 et l'infrastructure active, les critères runtime Eureka, Gateway, Config Server, Feign, RabbitMQ et Mailpit restent à démontrer.

## Limites de l'état actuel

- Le diagramme de cas d'utilisation exprime les rôles métier souhaités. Il ne garantit pas que chaque rôle ou chaque route soit protégé par une autorisation applicative.
- Le Gateway conserve certains alias historiques (`/api/departments/**`, `/api/suppliers/**`, `/api/invoices/**`, `/api/payments/**`, `/api/expenses/**`, `/api/reports/**`, `/api/users/**`, `/api/roles/**`) pour lesquels aucun contrôleur correspondant n'a été vérifié.
- `inventory-service` et le stock de `Product` dans `sales-service` sont deux modèles distincts, sans synchronisation implémentée.
- La réception d'une commande d'achat ne crée pas encore de mouvement de stock.
- Le passage d'une candidature à `HIRED` ne crée pas automatiquement un employé.
- `document-ai-service` suit les états du document et accepte le texte extrait ; aucun moteur OCR/IA n'est actuellement relié à ce flux.
- `accounting-service` stocke des écritures typées et calcule les totaux par devise ; il n'implémente pas encore un grand livre comptable complet.
