# Implémentation du jalon 6 — correspondance avec le TP

| Exigence | Dans ce projet | Comportement |
|---|---|---|
| Feign 1 | `PartnerClient` (`GET /api/partners/{id}`) | Circuit Breaker + Retry + timeouts, lecture tolérante, création stricte |
| Feign 2 | `ProductClient` (`GET /api/sales/products/{id}`) | Circuit Breaker + Retry + timeouts, lecture tolérante, création stricte |
| Classe d'enveloppe | `feign/ResilientRemoteReads.java` | Quatre points d'entrée annotés (`@Retry`, `@CircuitBreaker`, `@Bulkhead`) |
| Cache | `config/ResilienceCacheConfig.java` | Caffeine, 10 minutes, 1000 éléments/caches |
| Limite de débit | `@RateLimiter` sur `SalesOrderService.getOrderDetail` | Quota dépassé : DTO local, enrichissements `null` |
| Erreurs centralisées | `SalesExceptionHandler` et `common-lib/GlobalExceptionHandler` | 400/404/409/503, réponse `ProblemDetail` |
| Création idempotente | `SalesOrderService.createOrder` et `IdempotencyKeyLocker` | Même clé + même demande = même ID ; contenu différent = 409 |
| Démonstrations | `DEMONSTRATION.md` + collection Postman V6 | Normal, panne partenaire, panne produit, rejeu |

## Fichiers principaux

- `backend/sales-service/pom.xml` : starter Resilience4j Boot 4 + AspectJ ; Caffeine et Cache Spring. Le starter Spring Cloud CircuitBreaker existait déjà.
- `backend/config-repo/sales-service.yml` : timeouts, Retry, CircuitBreaker, Bulkhead, RateLimiter et override de l'URL produit.
- `backend/sales-service/src/main/java/com/smarterp/sales/feign/ResilientRemoteReads.java` : protège les **deux** clients Feign ; remplit le cache uniquement après un succès réseau.
- `backend/sales-service/src/main/java/com/smarterp/sales/SalesOrderService.java` : validation distante stricte, lecture tolérante, idempotence.
- `backend/sales-service/src/main/java/com/smarterp/sales/IdempotencyKeyLocker.java` : verrou de transaction PostgreSQL par clé.
- `backend/sales-service/src/main/java/com/smarterp/sales/SalesOrderRepository.java` : chargement avec lignes pour un DTO local même dans un fallback RateLimiter.
- `backend/sales-service/src/test/java/com/smarterp/sales/` : tests du jalon 6 ; test du jalon 5 réadapté à la nouvelle injection.

## Précautions métier

1. **Validation = stricte :** le cache sert seulement à la présentation ; un partenaire/produit indisponible bloque la création (503) et la confirmation, sans publication d'événement non validé.
2. **Consultation = tolérante :** les champs appartenant à la commande (`id`, `status`, `totalAmount`, lignes et montants) restent fournis, même si l'enrichissement distant échoue ; seuls les champs produits/partenaire peuvent être `null`.
3. **Erreurs métier non masquées :** Feign 404 est propagé ; une panne ne devient pas abusivement un 404.
4. **Idempotence :** clé de longueur 1–255, normalisée par `trim()` ; comparaison des IDs et quantités des lignes sans comparer les timestamps ni les prix (qui peuvent évoluer). Le verrou PostgreSQL est tenu jusqu'au commit/rollback et évite les créations concurrentes ; la contrainte UNIQUE en base reste appliquée.
5. **Réponse de rejeu :** l'API conserve l'interface V5 : **201** avec la commande initiale, et **409** si le contenu diverge. `POST /api/orders/{id}/confirm` garde la déduplication des événements de notification du jalon 5.
6. **Compatibilité :** le projet fourni utilise **Java 21, Boot 4.0.9 et Cloud 2025.1.4**. Les dépendances et annotations du TP ont été adaptées à ce socle ; aucune rétrogradation vers Boot 3 n'a été effectuée.
7. **Limite existante :** `ProductClient` utilise une requête Feign vers `sales-service` lui-même (et non un catalogue séparé) ; un override `PRODUCT_FEIGN_URL` rend possible une démonstration indépendante de panne produit. L'architecture existante n'a pas été refondue.

## Configuration

- Timeouts Feign : connexion 1000 ms, lecture 2000 ms **par tentative**.
- Retry : jusqu'à 3 tentatives ; attente 500 ms ; erreurs réseau/503 (la panne 5xx hors 503 est dégradée, mais n'est pas systématiquement retentée).
- Circuit Breaker : fenêtre 6, au moins 4 appels, seuil 50 %, pause OPEN 10 s partenaire / 5 s produit, 3 essais HALF_OPEN. Les 4xx Feign ne comptent pas comme erreurs du circuit.
- Bulkhead : 10 appels simultanés par dépendance, attente 0 ms.
- RateLimiter : 5 consultations enrichies par seconde ; le dépassement renvoie les données locales.

## Ce qui n'a pas changé

- API REST de création/confirmation et chemins `api/orders`, `api/partners`, `api/sales/products`.
- Schéma des commandes et de l'outbox (aucune migration requise).
- Publication RabbitMQ en outbox transactionnelle, consommation d'emails Mailpit.
- Services non concernés par le jalon 6.
