# SmartERP — Jalons 1 à 6

Mini-ERP basé sur **Java 21, Spring Boot 4, Spring Cloud, PostgreSQL, Eureka et API Gateway**. Les jalons précédents sont conservés. Le **jalon 5** ajoute un système de notification **asynchrone** après confirmation d'une commande : RabbitMQ (JSON), un `notification-service`, et un SMTP de test Mailpit.

> **Important :** une commande créée avec `POST /api/orders/new` est `PENDING` : elle **n'envoie pas d'email**. L'email est publié **uniquement après** `POST /api/orders/{id}/confirm` qui passe son état à `CONFIRMED`. La réponse HTTP n'attend jamais le SMTP.

## Jalon 6 — Résilience des commandes et idempotence

Le **jalon 6** protège les deux appels Feign de `sales-service` (partenaire + produit) avec **Circuit Breaker**, **Retry**, **timeouts** et **Bulkhead**, ajoute une **consultation tolérante** (cache Caffeine facultatif implémenté ici), un **RateLimiter**, et consolide la **gestion centralisée des erreurs HTTP**. Une création répétée avec **la même `idempotencyKey` et le même contenu** renvoie **201 avec le même ID** sans nouveau doublon ; une clé utilisée avec une autre commande renvoie **409**. Une validation distante indisponible renvoie **503**, alors que la lecture renvoie les champs locaux avec enrichissements en cache ou `null`.

**Pour tester tout le jalon 6 de A à Z :** [Guide de démonstration](docs/jalon-6/DEMONSTRATION.md) · [Correspondance avec le TP](docs/jalon-6/IMPLEMENTATION.md) · [Collection Postman J6](postman/SmartERP-Jalon6.postman_collection.json).

> Le client produit existant appelle `sales-service` lui-même. Un override optionnel `PRODUCT_FEIGN_URL` permet de démontrer une panne produit indépendante. Le système RabbitMQ/Mailpit du jalon 5 n'est pas modifié.

---

## 1. Architecture et ports

| Composant | Port local | Utilisation |
|---|---:|---|
| API Gateway | 8080 | Entrée HTTP `/api/**` |
| Eureka (discovery-server) | 8761 | Découverte des microservices |
| Config Server | 8888 | Configuration centralisée `backend/config-repo` |
| auth-service | 8081 | Authentification (jalons précédents) |
| company-service | 8082 | Entreprise (jalons précédents) |
| **partner-service** | **8083** | Clients et emails (`GET /api/partners/{id}`) |
| **sales-service** | **8084** | Commandes, confirmation, table outbox |
| accounting-service | 8085 | Comptabilité (jalons précédents) |
| document-ai-service | 8086 | Documents (jalons précédents) |
| **notification-service** | **8087** | Consommation des messages, SMTP, ping |
| PostgreSQL 17 | 5432 | 6 bases existantes ; outbox dans `invoice_db` |
| **RabbitMQ AMQP** | **5672** | Messages JSON persistants |
| **RabbitMQ Management** | **15672** | Monitoring files, DLQ |
| **Mailpit SMTP** | **1025** | Capture des emails (aucun email externe) |
| **Mailpit interface** | **8025** | Lire les emails reçus |
| Kafka (hérité) | 9092 | Infrastructure existante, non utilisée au jalon 5 |
| Kafka UI (hérité) | 8090 | Interface Kafka existante |
| pgAdmin (hérité) | 5050 | Interface PostgreSQL |

**Architecture complète :** [SVG](docs/architecture-jalon-5.svg) · [PNG](docs/architecture-jalon-5.png) · [Mermaid modifiable](docs/architecture-jalon-5.mmd) · [Graphviz source](docs/architecture-jalon-5.dot).

## 2. Pré-requis (Windows 10 / 11)

- JDK **21** avec `java -version`.
- Docker Desktop démarré (Linux containers) avec `docker compose version`.
- IntelliJ IDEA ou **Windows CMD** (aucun Maven global requis : `backend/mvnw.cmd`).
- Postman, collection prête dans `postman/SmartERP-Jalon5.postman_collection.json`.

> Les paramètres `localhost` supposent que **les services Java sont lancés sur l'ordinateur hôte**, et que **PostgreSQL, RabbitMQ et Mailpit sont dans Docker**. Si un jour les services Java sont eux aussi conteneurisés, remplacer `localhost` par les noms de service Docker.

## 3. Commandes Docker — démarrage

À la **racine du projet**, dans CMD :

```cmd
docker compose up -d postgres rabbitmq mailpit
docker compose ps
```

Kafka, Kafka UI et pgAdmin des anciens jalons peuvent aussi être démarrés :

```cmd
docker compose up -d
docker compose ps
```

Interfaces :

- RabbitMQ : http://localhost:15672 — **smarterp / smarterp_local** (valeurs de démonstration dans `docker-compose.yml`).
- Mailpit : http://localhost:8025 — ouvre les emails capturés.
- Eureka : http://localhost:8761 après lancement Java.

Ne jamais stocker de mots de passe réels dans Git. Les credentials fournis servent **uniquement à la démonstration locale**.

## 4. Compiler et lancer les services

Dans **CMD n° 1** :

```cmd
cd backend
mvnw.cmd clean install
```

`install` installe la dépendance locale `common-lib` utilisée par les services existants. Attendre la fin du build avant d'ouvrir les terminaux de lancement. Utilisez ensuite un terminal CMD par processus, en vous plaçant chaque fois dans le dossier `backend` :

| Ordre | Terminal CMD dans `backend` | Port |
|---:|---|---:|
| 1 | `mvnw.cmd -pl discovery-server spring-boot:run` | 8761 |
| 2 | `mvnw.cmd -pl config-server spring-boot:run` | 8888 |
| 3 | `mvnw.cmd -pl partner-service spring-boot:run` | 8083 |
| 4 | `mvnw.cmd -pl sales-service spring-boot:run` | 8084 |
| 5 | `mvnw.cmd -pl notification-service spring-boot:run` | 8087 |
| 6 | `mvnw.cmd -pl api-gateway spring-boot:run` | 8080 |

**Note de démarrage :** lancer les terminaux dans cet ordre et attendre le message d'application démarrée avant de passer au suivant. Config Server utilise le dépôt local `backend/config-repo`. Pour simplement tester les appels directs, le Gateway est optionnel : remplacer `localhost:8080` par `localhost:8084` pour les commandes et `localhost:8083` pour les partenaires.

Tests rapides dans CMD :

```cmd
curl http://localhost:8080/api/partners/1
curl http://localhost:8080/api/sales/ping
curl http://localhost:8080/api/notifications/ping
```

Valeur attendue du ping : `{"service":"notification-service","status":"UP"}`.

## 5. Scénario métier complet — commande confirmée → email

Le jeu de données déjà présent au jalon 4 contient : client `partnerId=1` **Atlas SARL**, email `contact@atlas.example`, actif ; produit `productId=1`, stock = 12, prix = 899.00. Les identifiants supposent une base initialisée par les migrations ; si les données ont été modifiées, récupérer les vrais IDs.

### Étape A — Créer une commande PENDING

Dans Postman :

```http
POST http://localhost:8080/api/orders/new
Content-Type: application/json
idempotencyKey: jalon5-test-001

{"partnerId":1,"lines":[{"productId":1,"quantity":1}]}
```

**Résultat attendu** : HTTP `201 Created`, `id` généré (ex. `1`), `status: "PENDING"`, montant `899.00`. **Aucun email à cette étape**.

### Étape B — Valider la commande

```http
POST http://localhost:8080/api/orders/1/confirm
```

**Résultat attendu** : HTTP `200 OK`, `status: "CONFIRMED"`, `id: 1` et `notificationStatus: "ACCEPTED"`. L'email n'est pas attendu dans le traitement HTTP. Si l'ID est différent de 1, remplacer 1 par l'ID retourné à l'étape A.

### Étape C — Vérifier le transport asynchrone

1. Dans RabbitMQ (`http://localhost:15672`) ouvrir **Queues and Streams** → `smarterp.notifications.queue`.
2. Dans Mailpit (`http://localhost:8025`), rechercher le sujet **`SmartERP - Confirmation de commande n°1`** et le destinataire `contact@atlas.example`.
3. Interroger `http://localhost:8025/api/v1/messages` pour l'inspection automatisée.
4. Dans PostgreSQL (`invoice_db`) examiner `sales_notification_outbox` pour le statut de l'événement : `PENDING` avant publication / `PUBLISHED` après confirmation du broker.

Exemple de requête SQL via Docker :

```cmd
docker compose exec postgres psql -U smarterp -d invoice_db -c "SELECT id,event_type,status,attempts,published_at FROM sales_notification_outbox ORDER BY id DESC LIMIT 10;"
```

**Contrat JSON publié :**

```json
{
  "eventId": "UUID-généré-pour-chaque-confirmation",
  "eventType": "ORDER_CONFIRMED",
  "orderId": 1,
  "customerEmail": "contact@atlas.example",
  "customerName": "Atlas SARL",
  "totalAmount": 899.00,
  "occurredAt": "2026-11-22T22:00:00Z"
}
```

Le champ `occurredAt` et `eventId` sont générés dynamiquement. Exchange = `smarterp.notifications.exchange`, routing key = `order.confirmed`, queue = `smarterp.notifications.queue`, DLQ = `smarterp.notifications.dlq`.

## 6. Scénarios d'erreurs et reprise différée

**Commande introuvable :** `POST /api/orders/999999/confirm` → **404** ; aucun événement RabbitMQ. **Partenaire suspendu :** commande avec `partnerId=3` → **400** ; aucun événement. **Stock insuffisant :** `productId=1, quantity=9999` → **400**. **Confirmation répétée :** la deuxième confirmation répond **200** et ne publie **pas** un deuxième événement.

### Consumer arrêté, puis relancé

1. Arrêter **uniquement** `notification-service` dans son terminal Java avec **Ctrl+C**. **Ne pas arrêter RabbitMQ.**
2. Créer une nouvelle commande avec une nouvelle `idempotencyKey`, puis la confirmer via Postman.
3. RabbitMQ → queue `smarterp.notifications.queue` : **Ready ≥ 1** ; Mailpit n'a pas reçu le nouvel email.
4. Relancer `mvnw.cmd -pl notification-service spring-boot:run` dans `backend`.
5. Vérifier **Ready → 0** et l'arrivée de l'email dans Mailpit : **traitement différé opérationnel**.

### RabbitMQ arrêté, puis relancé

1. `docker compose stop rabbitmq` (laisser PostgreSQL et les services Java démarrés).
2. Confirmer une nouvelle commande. Le `sales-service` reste responsable de la confirmation métier ; la table outbox contient **PENDING** tant que RabbitMQ est inaccessible (si RabbitMQ échoue au démarrage du service, relancer le service après remise en ligne).
3. `docker compose start rabbitmq` et vérifier la reprise du poller : état **PUBLISHED** dans l'outbox, puis email reçu (si le consommateur fonctionne).

### Email/JSON invalide, queue de quarantaine (DLQ)

1. Publier un JSON volontairement invalide dans l'exchange avec la requête Postman dédiée, via RabbitMQ Management API.
2. Le consommateur fait **3 tentatives** puis déplace le message dans la queue durable `smarterp.notifications.dlq`.
3. Corriger l'origine de l'erreur avant de réinjecter un message : la DLQ **n'est pas rejouée automatiquement**.
4. Si **Mailpit** est arrêté, les erreurs SMTP sont aussi réessayées puis dead-lettered ; relancer Mailpit **ne suffit pas** à rejouer la DLQ.

**Limite importante :** la livraison est *au moins une fois* (`at-least-once`). En cas de crash exactement entre l'envoi SMTP et l'accusé de réception RabbitMQ, un email peut exceptionnellement être dupliqué. L'idempotence de l'API métier empêche toutefois les nouvelles notifications issues d'une **deuxième confirmation HTTP**. Aucun système de déduplication SMTP à garantie `exactly-once` n'est annoncé.

## 7. Tests Postman et réponses attendues

Importer dans Postman :

- `postman/SmartERP-Jalon5.postman_collection.json`
- `postman/SmartERP-Local.postman_environment.json`

Sélectionner l'environnement **SmartERP Local - Jalon 5**. Exécuter dans l'ordre : « 01 — Création », « 02 — Confirmation », « 03 — Lecture », « 04 — Mailpit ». Les cas négatifs sont groupés ensuite. La première requête crée un `idempotencyKey` aléatoire, et stocke l'ID pour les suivantes. Les requêtes RabbitMQ utilisent une authentification Basic préconfigurée pour le laboratoire.

**Attendu**, sans prétendre à un test exécuté :

| Requête | HTTP attendu | Critère |
|---|---:|---|
| `POST /api/orders/new` avec stock disponible | 201 | status `PENDING`, ID enregistré |
| `POST /api/orders/{id}/confirm` | 200 | status `CONFIRMED` |
| `GET /api/orders/{id}` | 200 | status `CONFIRMED` |
| `GET /api/v1/messages` (Mailpit) | 200 | email avec le numéro de commande |
| `POST /api/orders/{id}/confirm` répété | 200 | reste confirmé, pas de nouvel outbox |
| `POST /api/orders/999999/confirm` | 404 | absent |
| `POST /api/orders/new` client suspendu | 400 | aucun email |
| `POST /api/orders/new` stock insuffisant | 400 | aucun email |
| `POST /api/orders/new` sans clé | 400 | en-tête obligatoire |
| POST RabbitMQ avec JSON invalide | 200 | `routed: true`, puis DLQ alimentée |

Les **captures de réponses d'exemple** sont dans `postman/REPONSES_ATTENDUES.md`. Elles sont illustratives : il faut lancer les services et Postman pour produire des réponses *réellement obtenues* dans votre environnement.

## 8. Configuration et fiabilité

| Variable `.env` / environnement Java | Valeur locale | Signification |
|---|---|---|
| `RABBITMQ_HOST` | `localhost` | Host AMQP côté Java |
| `RABBITMQ_PORT` | `5672` | Port AMQP |
| `RABBITMQ_USER` | `smarterp` | Connexion RabbitMQ |
| `RABBITMQ_PASSWORD` | `smarterp_local` | Secret local RabbitMQ |
| `SMTP_HOST` | `localhost` | Mailpit SMTP |
| `SMTP_PORT` | `1025` | Port SMTP |
| `SMTP_FROM` | `notifications@smarterp.local` | Expéditeur |
| `OUTBOX_POLL_MS` | `2000` | Fréquence de contrôle de l'outbox |
| `DB_HOST` | `localhost` | PostgreSQL côté Java |
| `DB_USERNAME` / `DB_PASSWORD` | `smarterp` | Accès PostgreSQL local |

**Remarque Windows :** les valeurs d'un fichier `.env` sont utilisées par `docker compose`, mais **ne sont pas injectées automatiquement dans Java** lancé par CMD. Les valeurs par défaut définies dans `application.yml` sont cohérentes avec ce fichier. Si vous les changez, faites également `set RABBITMQ_PASSWORD=...` (dans les terminaux Java concernés), et ajustez `DB_*`, `SMTP_*` si nécessaire.

- Messages **persistants** (`deliveryMode=PERSISTENT`), exchange/queue/DLQ **durables** et volume Docker `rabbitmqdata`.
- **Outbox transactionnelle** : `sales_orders` et `sales_notification_outbox` commitent ou rollbackent ensemble (migration Flyway `V3` uniquement, sans modifier les migrations existantes).
- Publication via **poller après commit** ; `publisher-confirm` RabbitMQ requis avant statut `PUBLISHED` ; retries exponentiels après indisponibilité du broker.
- Consumer `ack` automatique **après** `JavaMailSender.send`; maximum **3 tentatives** ; rejet définitif vers DLQ.
- HTTP métier **indépendant de Mailpit** : le SMTP est appelé seulement dans `notification-service`.

## 9. Tests unitaires, Git et arrêt

```cmd
cd backend
mvnw.cmd test
```

Classes ajoutées : `SalesOrderConfirmationTest`, `NotificationEmailServiceTest` (ne nécessitent pas de RabbitMQ ni de serveur SMTP). Les tests complets Postman **nécessitent** une infrastructure réellement lancée.

Pour intégrer ce ZIP à un dépôt Git existant (depuis la **racine** du projet) :

```cmd
git status
git add .
git commit -m "Jalon 5 : RabbitMQ, outbox transactionnelle, notifications Mailpit"
git push origin NOM_DE_VOTRE_BRANCHE
```

Attention : le ZIP livré ne contient **pas** d'historique `.git`, ni de preuve d'un push Git distant. Remplacez `NOM_DE_VOTRE_BRANCHE` par votre branche existante. Les anciens jalons ne sont pas supprimés.

Arrêter uniquement les services Docker du jalon 5 :

```cmd
docker compose stop rabbitmq mailpit
```

Arrêt global **sans effacer les volumes** : `docker compose down`. Évitez `down -v` car il supprimerait les données locales PostgreSQL et RabbitMQ.

## 10. Limites de la livraison

Le code, le schéma SVG/PNG, la collection Postman et les tests unitaires sont fournis. L'environnement de génération du ZIP ne fournit **ni Docker ni Maven local téléchargeable** : aucun démarrage réel de RabbitMQ/Mailpit, aucune compilation Maven, aucun test Postman réel et aucun push Git ne sont donc revendiqués. Les validations statiques (syntaxe JSON, XML, cohérence des fichiers) sont documentées séparément dans `docs/VERIFICATION.md`.
