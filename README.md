# TP2 — Application de paiement en microservices

Projet pédagogique Spring Boot / Java 17 / MySQL, composé de quatre projets Maven autonomes, avec mode de lancement dans Eclipse + XAMPP et mode Docker Compose.

## Contenu

- `customer-service` — gestion des clients (port 8081, base `customers_db`)
- `account-service` — comptes, soldes, statuts, débit/crédit et vérification du client (port 8082, base `accounts_db`)
- `transaction-service` — historique et coordination des virements avec compensation (port 8083, base `transactions_db`)
- `notification-service` — enregistrement et consultation des notifications (port 8084, base `notifications_db`)
- `docker-compose.yml` — lance les 4 services et un conteneur MySQL 8.4, avec un schéma/base séparé pour chaque microservice.

> TP2 d’origine demande PostgreSQL. À la demande de l’étudiant, cette version a été adaptée à MySQL/MariaDB de XAMPP et à Docker Compose. Les quatre bases restent isolées par service. En mode Compose, MySQL tourne dans un conteneur, donc il n’est pas nécessaire de lancer MySQL de XAMPP en même temps sur le port 3306.

## Mode A — Eclipse + XAMPP (MySQL)

1. Décompresser l’archive dans un dossier stable.
2. Ouvrir XAMPP Control Panel et démarrer **MySQL**. Vérifier que le port est `3306` (si le port diffère, modifier les quatre `DB_URL` dans les `application.properties`).
3. Ouvrir `http://localhost/phpmyadmin`, choisir l’onglet **SQL**, puis exécuter le contenu de `sql/init-databases.sql`. Le script crée les quatre bases séparées.
4. Dans Eclipse : **File → Import… → Maven → Existing Maven Projects**. Choisir le dossier `TP2-Microservices` décompressé, vérifier que les quatre `pom.xml` apparaissent, puis **Finish**. Faire **Maven → Update Project…** si demandé.
5. Utiliser un JDK 17+ : **Window → Preferences → Java → Installed JREs**. Vérifier que chaque projet compile avec ce JDK.
6. Pour ce mode local, les réglages par défaut supposent l’utilisateur XAMPP `root` sans mot de passe. Si tu as défini un mot de passe, modifier `DB_PASSWORD` dans chaque fichier `application.properties`, ou définir les variables d’environnement `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` dans Run Configurations.
7. Démarrer dans cet ordre, via la classe `*Application.java` → **Run As → Java Application** : Customer, Account, Notification, puis Transaction. Chaque projet est lancé sur son port dédié.

Si Eclipse ou XAMPP occupe déjà le port d’un service, arrêter l’application en conflit ou changer le port `server.port` correspondant.

## Mode B — Docker Compose (recommandé pour le scénario complet)

Prérequis : Docker Desktop (ou moteur Docker) avec Compose V2 démarré. Si XAMPP MySQL écoute déjà sur le port 3306, arrête-le pour libérer ce port : Compose lance son propre conteneur MySQL.

À la racine du projet :

```bash
cp .env.example .env
docker compose up --build -d
docker compose ps
docker compose logs -f
```

Les tables sont créées au démarrage par Hibernate. Les quatre bases sont créées par le script SQL au premier démarrage du volume MySQL. Les API sont disponibles sur `http://localhost:8081` à `:8084`.

Arrêt en conservant les données :

```bash
docker compose down
```

Les données sont persistées dans `mysql-data`. **Ne pas lancer `docker compose down -v`** si tu veux garder les données. Le script `init-databases.sql` n’est rejoué qu’à l’initialisation d’un volume vide.

Pour examiner les bases via phpMyAdmin de XAMPP avec le Compose MySQL, il faut connecter phpMyAdmin au serveur MySQL du conteneur (ou utiliser un client MySQL sur localhost:3306), avec `root` et le mot de passe de `.env`. Ne lance pas deux serveurs MySQL sur le même port.

## Endpoints

| Service | Méthode + chemin | Fonction |
|---|---|---|
| Customer | `POST /api/customers` | créer un client (201) |
| Customer | `GET /api/customers`, `GET /api/customers/{id}` | lister / consulter |
| Customer | `PUT /api/customers/{id}`, `DELETE /api/customers/{id}` | modifier / supprimer |
| Account | `POST /api/accounts`, `GET /api/accounts`, `GET /api/accounts/{id}` | créer / lister / consulter un compte |
| Account | `GET /api/accounts/customer/{customerId}` | comptes du client |
| Account | `PATCH /api/accounts/{id}/status?status=BLOCKED` | changer le statut |
| Account (interne, démo) | `POST /internal/accounts/{id}/debit` ou `/credit` | mouvement appelé par Transaction Service |
| Transaction | `POST /api/transactions/transfer` | effectuer un virement |
| Transaction | `GET /api/transactions`, `GET /api/transactions/{id}`, `GET /api/transactions/account/{accountId}` | historique |
| Notification | `POST /api/notifications`, `GET /api/notifications`, `GET /api/notifications/{id}` | créer / consulter |
| Notification | `GET /api/notifications/customer/{customerId}` | notifications d’un client |

Les opérations de débit/crédit sont exposées pour l’exercice sans authentification. Elles ne doivent pas être exposées ainsi en production.

## Scénario TP2 avec Postman

Importer `postman/TP2-Microservices.postman_collection.json`. Lancer les requêtes dans l’ordre de la collection : créer un client, créer deux comptes (soldes 1000 et 200), virer 250, vérifier les soldes 750 et 450, consulter l’historique et les notifications, puis tenter un virement de 10000 qui doit être refusé. Les identifiants sont mémorisés automatiquement dans les variables de collection. Garder les captures réelles Postman dans `captures/`.

Un scénario `curl` automatisé est disponible via `bash scripts/test-scenario.sh` lorsque tous les services sont lancés. Il crée ses propres données de démonstration.

## Communication et cohérence

Les services communiquent en HTTP REST. En local, les URLs sont `localhost`; dans Compose, les noms DNS sont `customer-service`, `account-service` et `notification-service`. Chaque service manipule uniquement sa base.

Le virement touche plusieurs bases et n’est pas atomique comme une transaction SQL locale. Le service enregistre l’opération, demande le débit puis le crédit et tente une compensation en re-créditant la source si le crédit destination échoue. C’est une Saga simplifiée, pas une garantie de transaction bancaire stricte. Le stockage durable des événements/outbox, les clés d’idempotence, les retries, la réconciliation et Kafka seraient nécessaires pour améliorer la robustesse. L’envoi de notification est best-effort après confirmation : son indisponibilité ne doit pas annuler un virement déjà terminé.

## Tests et preuves

Les projets sont des Maven standards et peuvent être testés séparément par `mvn test` dans chacun des quatre dossiers. Les preuves Postman doivent être prises après exécution sur ta machine; elles ne sont pas fabriquées dans l’archive.

> Ce code est uniquement un support pédagogique, pas un système bancaire réel. Les identifiants démonstration, les mouvements internes non protégés, les montants et la configuration de sécurité doivent être revus avant tout usage réel.
