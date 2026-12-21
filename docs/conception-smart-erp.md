# Conception fonctionnelle et technique de SmartERP

## 1. Vision et périmètre

SmartERP centralise les opérations commerciales, administratives et financières. Le rapport de projet fixe aussi un objectif de saisie assistée par IA, avec validation humaine obligatoire. Le dépôt implémente déjà les services de ventes, partenaires, achats, stocks, comptabilité, documents, ressources humaines, recrutement, réservations, authentification et notifications.

L'extension livrée dans ce dépôt est `analytics-service`. Elle répond au besoin de pilotage en réunissant des indicateurs existants, sans accès direct aux bases des autres services. L'extraction IA et sa validation sont des objectifs du rapport ; le service de documents actuel enregistre les documents et leur état, et le workflow complet de validation reste à confirmer/compléter.

## 2. Acteurs

| Acteur                 | Responsabilité principale                                                |
| ---------------------- | ------------------------------------------------------------------------ |
| Administrateur         | Gérer les comptes, les rôles et les sociétés                             |
| Responsable commercial | Gérer les produits et commandes, confirmer les ventes, consulter les KPI |
| Comptable              | Saisir paiements et dépenses, consulter les synthèses par devise         |
| Responsable achats     | Créer les commandes fournisseurs et suivre les réceptions                |
| Gestionnaire de stock  | Suivre les mouvements et traiter les alertes de réapprovisionnement      |
| Responsable RH         | Gérer les employés, offres et candidatures                               |
| Employé                | Consulter ses opérations, réservations et documents                      |
| Client / fournisseur   | Échanger avec l'entreprise selon les accès qui seront définis            |
| Candidat               | Soumettre une candidature                                                |

Les rôles décrivent le besoin fonctionnel. Les autorisations doivent être appliquées et testées côté serveur ; la présence d'un acteur dans le diagramme ne constitue pas une preuve de sécurité de chaque route.

## 3. Cas d'utilisation

```mermaid
flowchart LR
  Admin[Administrateur]
  Sales[Responsable commercial]
  Accountant[Comptable]
  Buyer[Responsable achats]
  Stock[Gestionnaire de stock]
  HR[Responsable RH]
  Employee[Employé]
  Candidate[Candidat]
  Partner[Client / fournisseur]

  Auth([S'authentifier])
  Accounts([Gérer utilisateurs et sociétés])
  SalesOps([Gérer produits et commandes])
  Confirm([Confirmer une commande])
  Dashboard([Consulter le tableau de bord])
  Finance([Gérer paiements et dépenses])
  Purchases([Gérer commandes d'achat])
  Inventory([Suivre stock et réapprovisionnement])
  HRFlow([Gérer employés et recrutement])
  Apply([Soumettre une candidature])
  Documents([Déposer et suivre un document])
  Reservations([Gérer une réservation])
  PartnerOps([Gérer les partenaires])

  Admin --> Auth
  Admin --> Accounts
  Admin --> PartnerOps
  Sales --> Auth
  Sales --> SalesOps
  Sales --> Confirm
  Sales --> Dashboard
  Accountant --> Auth
  Accountant --> Finance
  Accountant --> Dashboard
  Buyer --> Auth
  Buyer --> Purchases
  Buyer --> Inventory
  Stock --> Auth
  Stock --> Inventory
  HR --> Auth
  HR --> HRFlow
  Candidate --> Apply
  Employee --> Auth
  Employee --> Documents
  Employee --> Reservations
  Partner --> PartnerOps

  Confirm -. déclenche .-> Notify([Notifier la confirmation])
  Dashboard -. agrège .-> SalesOps
  Dashboard -. agrège .-> Finance
  Dashboard -. agrège .-> Inventory
```

### Fiche du cas principal : consulter le tableau de bord

| Élément          | Description                                                                                                                                           |
| ---------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------- |
| Identifiant      | UC-AN-01                                                                                                                                              |
| Acteurs          | Responsable commercial, comptable, gestionnaire de stock                                                                                              |
| Précondition     | L'utilisateur est autorisé à accéder aux indicateurs via le Gateway                                                                                   |
| Déclencheur      | L'acteur demande `/api/analytics/dashboard?currency=USD`                                                                                              |
| Résultat nominal | Les indicateurs de ventes, le résumé comptable dans la devise demandée et les articles en stock faible sont retournés avec leur état de disponibilité |
| Alternative      | Si une source est indisponible, ses données sont `null`, son état devient `UNAVAILABLE` et les résultats des autres sources restent disponibles       |
| Règle            | Les montants comptables restent séparés par devise ; aucun total multi-devise n'est calculé                                                           |

## 4. Diagramme d'activité : tableau de bord

```mermaid
flowchart TD
  Start([Début]) --> Request[Recevoir la requête du tableau de bord]
  Request --> Validate{Devise au format ISO 4217 ?}
  Validate -- Non --> BadRequest[Retourner HTTP 400]
  Validate -- Oui --> SalesCall[Lire les KPI de ventes via Feign]
  SalesCall --> SalesOk{Réponse disponible ?}
  SalesOk -- Oui --> SalesAvailable[Enregistrer les KPI et AVAILABLE]
  SalesOk -- Non --> SalesUnavailable[Enregistrer null et UNAVAILABLE]
  SalesAvailable --> AccountingCall[Lire le résumé comptable pour la devise]
  SalesUnavailable --> AccountingCall
  AccountingCall --> AccountingOk{Réponse disponible ?}
  AccountingOk -- Oui --> AccountingAvailable[Enregistrer le résumé et AVAILABLE]
  AccountingOk -- Non --> AccountingUnavailable[Enregistrer null et UNAVAILABLE]
  AccountingAvailable --> InventoryCall[Lire les articles à stock faible]
  AccountingUnavailable --> InventoryCall
  InventoryCall --> InventoryOk{Réponse disponible ?}
  InventoryOk -- Oui --> InventoryAvailable[Compter les alertes et AVAILABLE]
  InventoryOk -- Non --> InventoryUnavailable[Enregistrer null et UNAVAILABLE]
  InventoryAvailable --> Assemble[Assembler la réponse horodatée]
  InventoryUnavailable --> Assemble
  Assemble --> Response[Retourner HTTP 200 avec les états des sources]
  BadRequest --> End([Fin])
  Response --> End
```

La version actuelle exécute les appels Feign l'un après l'autre. Elle ne promet ni simultanéité ni cache ; ces optimisations pourront être ajoutées avec des timeouts et des tests de charge dédiés.

## 5. Technologies utilisées

| Couche                      | Technologie                         | Utilisation dans SmartERP                                          |
| --------------------------- | ----------------------------------- | ------------------------------------------------------------------ |
| Langage                     | Java 21                             | Code des services et compatibilité LTS du projet                   |
| Services                    | Spring Boot 4, Spring MVC           | API REST indépendantes                                             |
| Routage                     | Spring Cloud Gateway                | Point d'entrée HTTP et routage `lb://`                             |
| Découverte                  | Netflix Eureka                      | Enregistrement et résolution des services Feign                    |
| Configuration               | Spring Cloud Config                 | Configuration centralisée depuis `backend/config-repo`             |
| Appels synchrones           | Spring Cloud OpenFeign              | Agrégation des contrats REST existants par analytics               |
| Données                     | PostgreSQL, Spring Data JPA, Flyway | Bases dédiées aux services persistants ; analytics reste stateless |
| Événements                  | RabbitMQ                            | Confirmation de vente vers notification via outbox                 |
| Notifications               | SMTP, Mailpit local                 | Envoi et vérification des e-mails en développement                 |
| API docs / santé            | Springdoc OpenAPI, Actuator         | Documentation interactive et endpoints de santé                    |
| Tests                       | JUnit 5, Mockito, Maven             | Tests unitaires et build du réacteur                               |
| Conteneurs de développement | Docker Compose                      | PostgreSQL, RabbitMQ, Mailpit et outils locaux                     |
| Gestion de projet           | Scrum, Azure DevOps                 | Backlog, sprints, code et CI/CD selon le rapport                   |

## 6. Architecture et contrat d'analytics

`analytics-service` est enregistré auprès d'Eureka sur le port local `8100` et exposé par le Gateway sous `/api/analytics/**`. Il appelle :

- `GET /api/orders/dashboard` dans `sales-service` ;
- `GET /api/accounting/summary?currency=USD` dans `accounting-service` ;
- `GET /api/inventory/items/low-stock` dans `inventory-service`.

Endpoint livré : `GET /api/analytics/dashboard?currency=USD`.

La réponse contient `generatedAt`, `currency`, `sales`, `accounting`, `inventory` et `sourceStatus`. Un bloc de données est `null` si sa source échoue ; le statut indique alors `UNAVAILABLE`. Il n'y a pas de base analytics ni de jointure inter-base. Cette stratégie limite le couplage des données, mais le délai de réponse dépend encore des appels synchrones aux services sources.

## 7. Évolutions proposées

Ces services ne sont pas inclus dans le code livré ; ils sont des options de backlog à prioriser avec le Product Owner :

| Service proposé           | Valeur                                                                              | Dépendances / précaution                                                  |
| ------------------------- | ----------------------------------------------------------------------------------- | ------------------------------------------------------------------------- |
| `workflow-service`        | Circuit de validation humaine pour documents extraits par IA et autres approbations | Définir les états, rôles, délais, rejets et traces d'audit avant l'API    |
| `audit-service`           | Journal transverse des changements importants                                       | Publier des événements métier ; éviter les duplications des audits locaux |
| `customer-portal-service` | Espace externe client/fournisseur pour factures, commandes et documents             | Définir identité externe, consentement et autorisations objet par objet   |

## 8. Activité cible : document assisté par IA

Le rapport demande que l'IA préremplisse les champs et qu'une personne valide les résultats. Le diagramme suivant est une cible fonctionnelle, pas une affirmation que toute cette orchestration est déjà implémentée :

```mermaid
flowchart TD
  Start([Début]) --> Upload[Déposer un PDF, JPG, PNG ou XLSX]
  Upload --> Store[Enregistrer le document et son statut]
  Store --> Extract[Extraire les champs proposés par IA]
  Extract --> Confidence{Résultat exploitable ?}
  Confidence -- Non --> Manual[Compléter ou corriger manuellement]
  Confidence -- Oui --> Review[Afficher les champs préremplis]
  Manual --> Review
  Review --> Approve{Validation humaine ?}
  Approve -- Non --> Correct[Corriger ou rejeter]
  Correct --> Review
  Approve -- Oui --> Commit[Créer ou mettre à jour l'objet métier]
  Commit --> Audit[Tracer la décision et notifier si requis]
  Audit --> End([Fin])
```
