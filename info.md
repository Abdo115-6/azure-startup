# Où trouver les jalons V0 à V6 dans le code

Ce document relie chaque jalon de la grille d'évaluation aux fichiers du projet et résume leur rôle. Les fichiers de code et de configuration montrent l'implémentation présente dans le dépôt; ils ne prouvent pas à eux seuls que les scénarios fonctionnent une fois les services démarrés.

La grille complète envoyée sur WhatsApp est conservée dans [l'image de référence](WhatsApp%20Image%202026-12-02%20at%2020.14.38.jpeg).

## V0 — Architecture et documentation

- [README du projet](../README.md) : architecture générale, prérequis, commandes, ports et bases de données.
- [Diagrammes de classes des microservices](class-diagrams-microservices.md) : classes et relations par service.
- [Diagramme d'architecture du Jalon 5](architecture-jalon-5.svg) : vue du flux de notifications asynchrones.

Ce jalon est principalement documentaire : les diagrammes décrivent l'architecture et doivent être présentés avec le README.

## V1 — Couches, CRUD et validation

Exemple dans `employee-service` :

- [EmployeeController](../backend/employee-service/src/main/java/com/smarterp/employee/controller/EmployeeController.java) expose les opérations API des employés.
- [EmployeeService](../backend/employee-service/src/main/java/com/smarterp/employee/service/EmployeeService.java) porte la logique métier.
- [EmployeeRepository](../backend/employee-service/src/main/java/com/smarterp/employee/repository/EmployeeRepository.java) accède aux données.
- [Employee](../backend/employee-service/src/main/java/com/smarterp/employee/entity/Employee.java) représente l'entité persistée.
- [SaveEmployeeRequest](../backend/employee-service/src/main/java/com/smarterp/employee/dto/SaveEmployeeRequest.java) décrit et valide les données reçues.
- [Collection Postman de tous les services](../postman/SmartERP-All-Services.postman_collection.json) contient des requêtes de test.

Ensemble, ces couches permettent de créer, consulter et modifier les employés et de valider les entrées avant traitement.

## V2 — Découverte Eureka

- [DiscoveryServerApplication](../backend/discovery-server/src/main/java/com/smarterp/discovery/DiscoveryServerApplication.java) démarre le serveur Eureka.
- [Configuration partagée](../backend/config-repo/application.yml) contient les paramètres communs aux services, dont ceux des clients de découverte.

Eureka permet aux services de s'enregistrer et de découvrir les autres services par leur nom. Pour démontrer le jalon, démarrer les services et vérifier qu'ils apparaissent comme `UP` dans Eureka.

## V3 — API Gateway et Config Server

- [Configuration de l'API Gateway](../backend/config-repo/api-gateway.yml) définit les routes, notamment les destinations `lb://...` qui passent par la découverte et l'équilibrage de charge ; le fichier local de la Gateway ne contient que le nom de l'application et l'import du Config Server.
- [Configuration du Config Server](../backend/config-server/src/main/resources/application.yml) définit comment le serveur charge les configurations du dépôt.
- [Application Config Server](../backend/config-server/src/main/java/com/smarterp/config/ConfigServerApplication.java) démarre le serveur de configuration.

La Gateway fournit un point d'entrée commun et dirige les requêtes vers les microservices. Le Config Server centralise leur configuration. Le chargement effectif et le routage doivent être vérifiés avec les services démarrés.

## V4 — OpenFeign et agrégation

- [AnalyticsDashboardService](../backend/analytics-service/src/main/java/com/smarterp/analytics/service/AnalyticsDashboardService.java) rassemble les données de plusieurs services pour produire le tableau de bord.
- [ProcurementService](../backend/procurement-service/src/main/java/com/smarterp/procurement/service/ProcurementService.java) utilise les données fournisseur pour valider et enrichir les opérations d'achat.
- Exemples de clients Feign : [SalesDashboardClient](../backend/analytics-service/src/main/java/com/smarterp/analytics/client/SalesDashboardClient.java) et [AccountingClient](../backend/analytics-service/src/main/java/com/smarterp/analytics/client/AccountingClient.java).

OpenFeign permet à un service d'appeler une API distante de façon déclarative. L'agrégation assemble ces réponses dans une réponse métier plus complète.

## V5 — RabbitMQ et notifications

- [SalesOrderService](../backend/sales-service/src/main/java/com/smarterp/sales/service/SalesOrderService.java) confirme la commande et enregistre l'événement à publier.
- [SalesOutboxPublisher](../backend/sales-service/src/main/java/com/smarterp/sales/notifications/SalesOutboxPublisher.java) publie les événements en attente vers RabbitMQ.
- [NotificationConsumer](../backend/notification-service/src/main/java/com/smarterp/notification/consumer/NotificationConsumer.java) consomme l'événement et déclenche la notification.
- [Configuration du flux outbox](../backend/config-repo/sales-service.yml) contient notamment l'intervalle de vérification de l'outbox.

Le flux sépare la confirmation de commande de son traitement par le service de notification. Kafka apparaît dans certains éléments de configuration ou de documentation, mais le flux de notification décrit ici utilise RabbitMQ.

## V6 — Résilience, gestion des erreurs et idempotence

- [ResilientRemoteReads](../backend/sales-service/src/main/java/com/smarterp/sales/feign/ResilientRemoteReads.java) applique les mécanismes de résilience aux lectures distantes, notamment Retry et Circuit Breaker.
- [Configuration Sales](../backend/config-repo/sales-service.yml) définit les délais Feign et les paramètres de Retry et Circuit Breaker.
- [SalesOrderService](../backend/sales-service/src/main/java/com/smarterp/sales/service/SalesOrderService.java) traite la clé d'idempotence lors de la création : la même clé et la même demande renvoient la commande existante; la même clé avec une demande différente provoque un conflit.
- [SalesExceptionHandler](../backend/sales-service/src/main/java/com/smarterp/sales/exception/SalesExceptionHandler.java) convertit les erreurs du domaine en réponses HTTP.
- [SalesOrderIdempotencyTest](../backend/sales-service/src/test/java/com/smarterp/sales/SalesOrderIdempotencyTest.java) couvre des cas d'idempotence.
- [Guide de validation du Jalon 6](jalon-6/VALIDATION.md) décrit les vérifications déjà faites et celles qui restent à exécuter.

Retry réessaie certains appels temporaires; Circuit Breaker limite les appels vers un service défaillant; les timeouts bornent leur durée. L'idempotence empêche de créer une seconde commande lors du rejeu d'une même demande.

## État des vérifications

La présence des classes, configurations, collections Postman et tests ne signifie pas que les parcours distribués ont été exécutés. Le [guide de validation V6](jalon-6/VALIDATION.md) précise que le build Maven, les tests JUnit et les scénarios HTTP/RabbitMQ doivent encore être lancés dans un environnement avec JDK 21 et l'infrastructure active.
