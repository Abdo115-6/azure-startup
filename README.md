# SmartERP

## Description du projet

**SmartERP** est une application de gestion d'entreprise (ERP) construite en **architecture microservices** avec Spring Boot et Spring Cloud. Elle permet de gérer les **partenaires** (clients/fournisseurs), le **catalogue de produits** et les **commandes de vente**, et d'**informer automatiquement le client par e-mail** lorsqu'une commande est confirmée.

Le périmètre du jalon init comprend **trois services métier** :

| Service métier | Responsabilité |
|---|---|
| `partner-service` | Gestion des partenaires (nom, e-mail, état actif/suspendu). |
| `sales-service` | Gestion des produits et des commandes de vente (lignes de commande, statut, total). |
| `notification-service` | Envoi des e-mails de confirmation de commande. |

Ces services sont complétés par un **serveur Eureka** (`discovery-server`) pour la découverte de services et une **API Gateway** (`api-gateway`), point d'entrée unique pour le front-end. Chaque service métier possède sa propre base de données ; aucune clé étrangère ne traverse les services (les références entre services se font par identifiant, ex. `partnerId`).

---

## Diagramme de classes UML global

![Diagramme de classes UML global](docs/diagramme_classes_global.svg)

Chaque service est représenté avec ses classes (entité, DTO, contrôleur, service, repository) et leurs relations internes. Les **flèches rouges en pointillés** matérialisent les **dépendances entre services**, sans préjuger du protocole de communication.

Code couleur : 🟩 `partner-service` · 🟦 `sales-service` · 🟧 `notification-service` · ⬜ `common-lib` (`BaseEntity`).

- **`sales-service` → `partner-service`** : une commande référence un partenaire (`partnerId`). À la création et à la confirmation, `SalesOrderService` consulte le partenaire (via `PartnerClient`) pour vérifier qu'il est actif et récupérer son e-mail.
- **`sales-service` → `notification-service`** : à la confirmation d'une commande, `sales-service` émet un événement `OrderConfirmedEvent` que `notification-service` consomme pour envoyer l'e-mail au client.
- **`SalesOrderLine` → `Product`** : la ligne référence un produit par `productId` ; produits et commandes appartiennent au même service `sales-service`.
- Toutes les entités héritent de `BaseEntity` (identifiant, version pour le verrouillage optimiste, champs d'audit), fournie par la bibliothèque partagée `common-lib`.

---

## Architecture — les cinq applications

![Architecture des cinq applications et de leurs ports](docs/architecture_5_applications.svg)

| # | Application | Rôle | Port |
|:-:|---|---|:-:|
| 1 | `api-gateway` | Point d'entrée unique, routage vers les services | **8080** |
| 2 | `discovery-server` | Serveur Eureka : registre et découverte des services | **8761** |
| 3 | `partner-service` | Service métier : partenaires | **8098** |
| 4 | `sales-service` | Service métier : produits et commandes de vente | **8099** |
| 5 | `notification-service` | Service métier : notifications e-mail | **8087** |

> Les autres modules du dépôt (`auth-service`, `company-service`, `accounting-service`, `document-ai-service`, `config-server`) ne sont pas inclus dans ce schéma : ils sont hors du périmètre des cinq applications du jalon init.

---

## Diagrammes modifiables

| Diagramme | Source (Graphviz) | Vectoriel | Image |
|---|---|---|---|
| Classes UML global | [DOT](docs/diagramme_classes_global.dot) | [SVG](docs/diagramme_classes_global.svg) | [PNG](docs/diagramme_classes_global.png) |
| Architecture des cinq applications | [DOT](docs/architecture_5_applications.dot) | [SVG](docs/architecture_5_applications.svg) | [PNG](docs/architecture_5_applications.png) |

Pour les régénérer (Graphviz installé) :

```bash
dot -Tsvg docs/diagramme_classes_global.dot -o docs/diagramme_classes_global.svg
dot -Tsvg docs/architecture_5_applications.dot -o docs/architecture_5_applications.svg
```
