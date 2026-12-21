# Jalon 6 — Plan de démonstration (SmartERP)

Ce guide est adapté au **projet fourni** ; il ne reprend pas les URLs `/commandes/...` du projet pédagogique. Les réponses indiquées sont **attendues**, pas des résultats déjà exécutés.

## 1. Démarrage sur Windows / CMD

Prérequis : JDK 21, Docker Desktop pour l'infrastructure **déjà présente au jalon 5**, et les commandes Maven Wrapper fournies par le dépôt. Les services Java restent hors Docker.

À la racine du dépôt :

```cmd
docker compose up -d postgres rabbitmq mailpit
cd backend
mvnw.cmd clean install
```

Ouvrir six terminaux **CMD**, chacun dans `backend`, et lancer un à un :

```cmd
mvnw.cmd -pl discovery-server spring-boot:run
mvnw.cmd -pl config-server spring-boot:run
mvnw.cmd -pl partner-service spring-boot:run
mvnw.cmd -pl sales-service spring-boot:run
mvnw.cmd -pl notification-service spring-boot:run
mvnw.cmd -pl api-gateway spring-boot:run
```

Les deux premiers services sont importants : `sales-service` récupère dans `config-repo/sales-service.yml` la configuration des **2 Circuit Breakers, Retries, timeouts, Bulkheads et RateLimiter**. Redémarrer sales-service si cette configuration change. Les appels peuvent aussi passer directement sur le port **8084** en remplaçant `8080`.

Jeux de données initiaux : partenaire `1` (actif) ; produit `1` (899.00, stock 12). Adaptez les IDs si votre BDD a déjà été modifiée. Garder la même clé pour les demandes rejouées ; choisir une nouvelle clé pour un nouvel essai métier.

## 2. Démonstration A — fonctionnement normal : 201 puis 200

```cmd
curl -i -X POST http://localhost:8080/api/orders/new -H "Content-Type: application/json" -H "idempotencyKey: v6-demo-alpha-001" -d "{\"partnerId\":1,\"lines\":[{\"productId\":1,\"quantity\":1}]}"
```

**Attendu :** 201 Created, `id` généré, `status: PENDING`, prix 899.00. Conserver cet `id` sous le nom `ORDER_ID`.

```cmd
curl -i http://localhost:8080/api/orders/ORDER_ID/detail
```

**Attendu :** 200 OK, informations du partenaire et du produit non nulles.

## 3. Démonstration B — idempotence (rejeu)

Rejouer **strictement la même commande avec la même clé** :

```cmd
curl -i -X POST http://localhost:8080/api/orders/new -H "Content-Type: application/json" -H "idempotencyKey: v6-demo-alpha-001" -d "{\"partnerId\":1,\"lines\":[{\"productId\":1,\"quantity\":1}]}"
```

**Attendu :** 201 Created **avec le même `id`** ; aucune ligne supplémentaire dans `sales_orders` ni dans `sales_order_lines`. Il ne s'agit pas d'une deuxième création : le serveur restitue la commande existante. Les requêtes concurrentes de même clé sont sérialisées dans PostgreSQL (`pg_advisory_xact_lock`). La contrainte UNIQUE sur `idempotency_key` est conservée.

Rejouer **la même clé mais une autre quantité** :

```cmd
curl -i -X POST http://localhost:8080/api/orders/new -H "Content-Type: application/json" -H "idempotencyKey: v6-demo-alpha-001" -d "{\"partnerId\":1,\"lines\":[{\"productId\":1,\"quantity\":2}]}"
```

**Attendu :** 409 Conflict (clé déjà utilisée avec une autre demande) ; aucun doublon.

Facultatif, preuve SQL :

```cmd
docker compose exec postgres psql -U smarterp -d invoice_db -c "SELECT id,idempotency_key,status,total_amount FROM sales_orders WHERE idempotency_key = 'v6-demo-alpha-001';"
```

**Attendu :** exactement 1 ligne. Une clé déjà présente en base d'un ancien test peut produire un ID déjà créé ; modifier la clé pour une démonstration neuve.

## 4. Démonstration C — panne de partner-service : cache en lecture / 503 en écriture

1. Avec les services en marche, consulter `GET /api/orders/ORDER_ID/detail` au moins une fois : le cache du `sales-service` est alimenté (durée 10 minutes, capacité 1000 entrées par cache).
2. Arrêter **uniquement partner-service** : Ctrl+C dans son terminal. Attendre sa désinscription d'Eureka si nécessaire.
3. Refaire `GET /api/orders/ORDER_ID/detail` : **200 OK**. Le partenaire est servi à partir du cache si son entrée est encore présente ; en l'absence de cache, `partnerName` et `partnerEmail` sont `null` et les données locales de la commande restent disponibles.
4. **Avec une clé inédite** :

```cmd
curl -i -X POST http://localhost:8080/api/orders/new -H "Content-Type: application/json" -H "idempotencyKey: v6-demo-down-001" -d "{\"partnerId\":1,\"lines\":[{\"productId\":1,\"quantity\":1}]}"
```

**Attendu :** **503 Service Unavailable**, format `ProblemDetail`, message d'indisponibilité du partenaire. Aucun INSERT. La création ne se fie **jamais** au cache.

5. Refaire l'appel de création si nécessaire pour observer l'ouverture du circuit `partners` (fenêtre 6 appels, au moins 4, seuil 50 %). Avec le Retry (3 tentatives au plus pour 503/erreur réseau) et les timeouts (1000 ms connexion, 2000 ms lecture), les tentatives inutiles sont limitées lorsque le circuit est ouvert.
6. Relancer `partner-service`. Le circuit se réouvre progressivement après 10 s d'attente en état OPEN (HALF_OPEN puis CLOSED si les appels réussissent). **La clé de création en échec peut être réutilisée**, car aucune commande n'a été enregistrée.

## 5. Démonstration D — panne du second Feign (produits)

**Particularité du dépôt fourni :** `ProductClient` appelle `sales-service` lui-même, tandis que `PartnerClient` appelle `partner-service`. Arrêter `sales-service` arrêterait aussi l'API testée. Pour simuler uniquement la dépendance produit :

1. Arrêter `sales-service` dans son terminal.
2. Dans le terminal **CMD** où vous le relancerez, depuis `backend` :

```cmd
set PRODUCT_FEIGN_URL=http://127.0.0.1:18084
mvnw.cmd -pl sales-service spring-boot:run
```

3. Avec les autres services actifs, envoyer `GET /api/orders/ORDER_ID/detail` : 200 avec données locales, enrichissement produit nul (le cache Caffeine de `sales-service` vient d'être vidé par le redémarrage).
4. Envoyer `POST /api/orders/new` avec `idempotencyKey: v6-demo-product-down-001` : **503**, car la vérification distante du produit a échoué. Le partenaire, lui, peut encore être vérifié.
5. Restaurer la configuration dans le terminal CMD qui lance `sales-service` :

```cmd
set PRODUCT_FEIGN_URL=
mvnw.cmd -pl sales-service spring-boot:run
```

Le client produit utilise de nouveau Eureka en l'absence d'URL explicite. Le Circuit Breaker `products` attend 5 s en OPEN avant de tester la reprise.

## 6. Démonstration E — erreurs métier

- Partenaire inexistant (`partnerId: 999999`) : **404** (Feign 404 non réessayé, non masqué).
- Partenaire suspendu (`partnerId: 3` dans les données du dépôt) : **400**.
- Stock insuffisant (`productId: 1`, `quantity: 9999`) : **400**.
- Création rejouée avec même clé + contenu différent : **409**.
- Dépendance distante indisponible en création : **503**.

Le gestionnaire centralisé du service de vente renvoie des réponses structurées de type `ProblemDetail`.

## 7. Démonstration F — protections supplémentaires du TP

- **RateLimiter :** régler temporairement dans `backend/config-repo/sales-service.yml` `limit-for-period: 1` et `limit-refresh-period: 10s`, puis redémarrer `sales-service`. Envoyer deux `GET /api/orders/ORDER_ID/detail` à la suite : **200 dans les deux cas**, mais le second retourne uniquement les champs locaux (pas d'appels Feign).
- **Bulkhead :** régler temporairement `partners.max-concurrent-calls: 1`, puis déclencher simultanément deux lectures d'un partenaire lent (un serveur HTTP de test peut servir de dépendance distante). Le second appel ne reste pas bloqué en file d'attente ; pour les lectures, le repli renvoie les champs distants à `null` (sans cache). Une validation métier en création renvoie 503.
- **Caffeine :** les lectures Feign réussies alimentent les caches `partners`/`products`. Les données expirent après 10 minutes et sont perdues au redémarrage de `sales-service`.

Revenir aux seuils d'origine ensuite (`5` requêtes par seconde ; `10` appels simultanés). Les fonctionnalités RabbitMQ/Mailpit de la confirmation de commande (jalon 5) restent inchangées.

## 8. Commandes de vérification

```cmd
cd backend
mvnw.cmd -pl sales-service -am test
```

Les tests ajoutés couvrent le rejeu de la même clé, le conflit d'idempotence, l'échec strict en création, les DTO en lecture dégradée, le repli cache, la consultation limitée et la confirmation sans doublon d'événement. Le comportement réel du circuit et des délais d'attente se démontre aussi en lançant les services et en effectuant les scénarios précédents. Une collection Postman spécifique se trouve dans `postman/SmartERP-Jalon6.postman_collection.json`.
