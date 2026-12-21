# Architecture technologique

Cette vue complete le diagramme fonctionnel avec les technologies et les flux de communication effectivement configures dans le depot.

```mermaid
flowchart TB
    client["Frontend / Postman"] -->|"HTTP :8080"| gateway["API Gateway<br/>Spring Cloud Gateway WebFlux"]

    subgraph platform["Services de plateforme"]
        eureka["Discovery Server<br/>Netflix Eureka :8761"]
        config["Config Server<br/>Spring Cloud Config :8888"]
        configRepo["config-repo<br/>configuration native locale"]
        config -->|"lit les fichiers YAML"| configRepo
    end

    subgraph apps["Services Spring Boot (Java 21)"]
        auth["auth-service"]
        company["company-service"]
        employee["employee-service"]
        recruitment["recruitment-service"]
        partner["partner-service"]
        sales["sales-service"]
        accounting["accounting-service"]
        analytics["analytics-service"]
        documents["document-ai-service"]
        reservations["reservation-service"]
        inventory["inventory-service"]
        procurement["procurement-service"]
        notifications["notification-service"]
    end

    gateway -->|"HTTP; routes lb://service-name"| apps
    gateway -.->|"enregistrement et decouverte"| eureka
    apps -.->|"enregistrement des services"| eureka
    config -.->|"configuration centralisee au demarrage"| gateway
    config -.->|"configuration centralisee au demarrage"| apps

    sales -->|"OpenFeign HTTP via Eureka: PartnerClient"| partner
    procurement -->|"OpenFeign HTTP via Eureka: PartnerClient"| partner
    sales -.->|"OpenFeign: ProductClient vers /api/sales/products"| sales
    analytics -->|"OpenFeign: /api/orders/dashboard"| sales
    analytics -->|"OpenFeign: /api/accounting/summary"| accounting
    analytics -->|"OpenFeign: /api/inventory/items/low-stock"| inventory

    subgraph data["Donnees relationnelles"]
        postgres[("PostgreSQL :5432<br/>bases de donnees separees par service")]
    end
    apps -->|"Spring Data JPA / JDBC except notification; Flyway"| postgres

    subgraph messaging["Evenements de notification"]
        outbox[("Outbox transactionnelle<br/>sales_notification_outbox")]
        publisher["Sales outbox publisher"]
        exchange{{"RabbitMQ direct exchange<br/>smarterp.notifications.exchange"}}
        queue[("Queue durable<br/>smarterp.notifications.queue<br/>routing key: order.confirmed")]
        deadExchange{{"Dead-letter exchange<br/>smarterp.notifications.dlx"}}
        deadQueue[("Queue durable DLQ<br/>smarterp.notifications.dlq")]
        consumer["NotificationConsumer<br/>@RabbitListener"]

        outbox -->|"poll apres commit"| publisher
        publisher -->|"AMQP :5672"| exchange
        exchange -->|"order.confirmed"| queue
        queue --> consumer
        queue -.->|"echec de traitement"| deadExchange
        deadExchange -->|"order.confirmed.dead"| deadQueue
    end

    consumer -->|"SMTP :1025"| mailpit["Mailpit SMTP<br/>interface :8025"]

    kafka["Kafka :9092<br/>conteneur local present; non utilise dans le flux applicatif de notification"]

    classDef platformNode fill:#e8f1fb,stroke:#376b9b,color:#142b40
    classDef appNode fill:#edf5ee,stroke:#4d8056,color:#1f3823
    classDef messagingNode fill:#fff3df,stroke:#b77a24,color:#4b3210
    classDef databaseNode fill:#f1edf9,stroke:#72569c,color:#302443
    classDef unusedNode fill:#f2f2f2,stroke:#858585,color:#444,stroke-dasharray:5 5

    class eureka,config,configRepo platformNode
    class gateway,auth,company,employee,recruitment,partner,sales,accounting,analytics,documents,reservations,inventory,procurement,notifications appNode
    class exchange,queue,deadExchange,deadQueue,outbox,publisher,consumer,mailpit messagingNode
    class postgres databaseNode
    class kafka unusedNode
```

## Lecture du diagramme

- Le Gateway est le point d'entree HTTP. Il route vers les services avec des URI `lb://`; Eureka fournit la decouverte des instances.
- Config Server distribue les fichiers YAML du depot `backend/config-repo`. Le Gateway et les services sont configures pour importer cette configuration.
- Les appels inter-services synchrones identifies utilisent OpenFeign: Sales et Procurement appellent Partner. Sales utilise aussi `ProductClient` vers son propre endpoint de recherche produit.
- `analytics-service` agrège les indicateurs existants de Sales, Accounting et Inventory via OpenFeign/Eureka. Il ne lit pas leurs bases ; chaque source est signalée `AVAILABLE` ou `UNAVAILABLE` et une source en panne n'efface pas les autres résultats.
- La confirmation de vente est publiee via une outbox apres commit, puis relayee par RabbitMQ. Notification consomme l'evenement et envoie un e-mail via SMTP; les messages en echec peuvent rejoindre la DLQ.
- PostgreSQL est partage comme instance locale, avec des bases applicatives separees. Les services de persistance utilisent JPA/JDBC et Flyway; notification-service n'a pas de base relationnelle.
- Kafka est demarre par Docker Compose et apparait dans la configuration partagee, mais aucun flux Kafka applicatif n'est utilise dans le parcours de notification documente ici.
