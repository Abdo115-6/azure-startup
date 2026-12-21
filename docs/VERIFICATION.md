# Vérification du livrable

- Projet original conservé dans son arborescence ; seuls les fichiers nécessaires au Jalon 5 sont ajoutés ou modifiés.
- Vérifications statiques prévues : analyse XML de tous les POM, de JSON (Postman), cohérence du routage, chemin d'architecture SVG/PNG et présence des fichiers Java.
- **Non exécutés dans l'environnement de préparation** : `mvnw.cmd clean install`, tests JUnit, démarrage Docker, test SMTP réel, tests Postman, push Git ; pas de Docker et téléchargement Maven indisponible.
- Résultats attendus (non observés) répertoriés dans `postman/REPONSES_ATTENDUES.md`.

## Contrôle après extraction sur votre ordinateur

1. `docker compose config` : vérifie la syntaxe et les variables Docker.
2. `docker compose up -d postgres rabbitmq mailpit` : démarre les composants.
3. `cd backend && mvnw.cmd clean install` : compile tous les modules et exécute JUnit.
4. Démarre les six services essentiels (voir README).
5. Exécute la collection Postman ; vérifie Mailpit et la file RabbitMQ.
6. Arrête le consommateur, confirme une commande et redémarre le consommateur.
7. Teste l'injection JSON invalide et contrôle la DLQ.
