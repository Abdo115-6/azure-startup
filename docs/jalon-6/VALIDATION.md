# Validation — état de la livraison

## Vérifications effectuées sur les fichiers

- Lecture de la structure source du ZIP J5 et du TP V6 (8 pages).
- Vérification syntaxique des fichiers XML, YAML et JSON avec des parseurs.
- Contrôle statique : 2 instances Retry, 2 Circuit Breaker, timeouts Feign, 2 clients protégés, méthode de création idempotente, gestionnaire d'erreurs et confirmation conservée.
- Contrôle des classes Java avec le compilateur Java 21 en mode analyse sans dépendances : aucun message de type erreur de syntaxe Java n'a été relevé ; les dépendances externes ne sont pas disponibles dans cet environnement.

## Vérification à effectuer sur votre ordinateur

Le téléchargement du Maven Wrapper a échoué dans l'environnement de préparation (Maven Central inaccessible). **Le build Maven, les tests JUnit, la compilation réelle et les scénarios HTTP/RabbitMQ n'ont pas été exécutés ici.**

Sous Windows, depuis `backend` :

```cmd
mvnw.cmd clean install
mvnw.cmd -pl sales-service -am test
```

Puis exécuter `docs/jalon-6/DEMONSTRATION.md`, les requêtes Postman du jalon 6 et les scénarios d'indisponibilité. Les réponses HTTP mentionnées dans la documentation sont des attentes à valider sur une instance réellement démarrée.
