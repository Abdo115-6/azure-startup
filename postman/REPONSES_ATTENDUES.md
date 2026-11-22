# Jalon 5 — Exemple de requêtes et réponses **attendues** (non exécutées)

Les réponses ci-dessous sont des **exemples de résultats attendus**, et **non** des captures de tests réels : `id`, date et prix dépendent de vos données. La collection Postman vérifie automatiquement les statuts et les champs principaux.

## A. Création réussie

```http
POST /api/orders/new
idempotencyKey: UUID différent à chaque test
Content-Type: application/json

{"partnerId":1,"lines":[{"productId":1,"quantity":1}]}
```

**201 Created** (exemple partiel) :

```json
{
  "id": 1,
  "partnerId": 1,
  "partnerName": "Atlas SARL",
  "partnerEmail": "contact@atlas.example",
  "status": "PENDING",
  "totalAmount": 899.00,
  "lines": [{"productId":1,"quantity":1,"unitPrice":899.00,"subtotal":899.00}]
}
```

## B. Confirmation réussie

```http
POST /api/orders/1/confirm
```

**200 OK** (exemple partiel) :

```json
{"id":1,"status":"CONFIRMED","totalAmount":899.00,"notificationStatus":"ACCEPTED"}
```

Résultat asynchrone attendu Mailpit :

```text
To: contact@atlas.example
Subject: SmartERP - Confirmation de commande n°1

Bonjour Atlas SARL,

Votre commande n°1 a été confirmée.
Montant total : 899.00
```

## C. Confirmation répétée, sans deuxième événement

```http
POST /api/orders/1/confirm
```

**200 OK** : le champ `status` reste `CONFIRMED`. **Nombre de lignes `sales_notification_outbox` inchangé** pour la commande.

## D. Confirmation d'une commande inexistante

```http
POST /api/orders/999999/confirm
```

**404 Not Found** (réponse Spring `ProblemDetail`, champs variables) :

```json
{"status":404,"detail":"Sales order with id 999999 not found"}
```

## E. Client suspendu

```http
POST /api/orders/new
idempotencyKey: clé-nouvelle
Content-Type: application/json

{"partnerId":3,"lines":[{"productId":1,"quantity":1}]}
```

**400 Bad Request** (extrait) :

```json
{"status":400,"detail":"Client suspendu"}
```

## F. Stock insuffisant

```http
POST /api/orders/new
idempotencyKey: clé-nouvelle
Content-Type: application/json

{"partnerId":1,"lines":[{"productId":1,"quantity":9999}]}
```

**400 Bad Request** (extrait) :

```json
{"status":400,"detail":"Stock insuffisant pour le produit 1"}
```

## G. Message RabbitMQ invalide

```http
POST /api/exchanges/%2F/smarterp.notifications.exchange/publish
Authorization: Basic smarterp / smarterp_local
Content-Type: application/json

{
  "properties": {"content_type":"application/json", "delivery_mode": 2},
  "routing_key": "order.confirmed",
  "payload": "{invalide-json",
  "payload_encoding": "string"
}
```

**200 OK** (RabbitMQ Management API) :

```json
{"routed":true}
```

Après 3 tentatives en échec, `smarterp.notifications.dlq` reçoit le message. Ce **n'est pas** un résultat de test déjà exécuté.

## H. Consumer arrêté puis redémarré

Pendant l'arrêt : commande confirmée, compteur **Ready** de la queue principale augmenté (≥1), **aucun nouvel email**. Après redémarrage : compteur **Ready** redescend et l'email apparaît dans Mailpit. À vérifier manuellement à l'aide du protocole du README.
