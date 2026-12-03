# TP2 — Réponses aux questions de synthèse

1. **Rôle des microservices :** Customer Service possède et gère les profils client; Account Service possède les comptes, soldes et statuts; Transaction Service orchestre les virements et conserve leur historique; Notification Service stocke les messages de notification associés aux clients.
2. **Pourquoi quatre bases ?** Chaque service est propriétaire de ses données, peut faire évoluer et déployer son schéma indépendamment. Cela réduit le couplage et évite qu’un service lise/écrive directement les tables d’un autre. Les références `customerId` et `accountId` sont des identifiants logiques; les vérifications passent par HTTP.
3. **Entité / repository / service / contrôleur :** l’entité JPA représente les données persistées; le repository abstrait les opérations d’accès à la base; le service applique les règles métier; le contrôleur traduit HTTP en appels métier et choisit les réponses HTTP.
4. **`BigDecimal` :** les `float` et `double` sont approximatifs en binaire. `BigDecimal` conserve une représentation décimale appropriée à des montants et permet de contrôler précision et arrondi.
5. **Communication dans Docker :** les services s’appellent en HTTP REST sur le réseau Compose en utilisant les noms des services comme noms d’hôtes (par ex. `http://account-service:8082`). `localhost` dans un conteneur désigne ce conteneur lui-même, pas les autres.
6. **Notification Service indisponible :** avec la stratégie de démonstration, le virement déjà confirmé reste terminé, mais la notification peut manquer. En production, il faut une outbox persistante, retry avec backoff, idempotence et supervision afin de ne pas perdre l’événement.
7. **Limite d’une transaction SQL classique :** une transaction locale ne couvre que sa base/connexion. Ici, les débits, crédits et historique sont répartis entre plusieurs services et bases; pas de transaction ACID unique sans protocole distribué, et les appels HTTP peuvent échouer partiellement.
8. **Docker Compose :** décrit les images, variables, ports, dépendances, réseaux et volumes en un seul fichier, puis permet de construire/démarrer/arrêter l’environnement complet avec quelques commandes reproductibles.
9. **Volumes Docker :** conservent les fichiers de la base au-delà de l’arrêt ou de la recréation du conteneur; sans volume, les données contenues seulement dans le conteneur risquent d’être perdues.
10. **Kafka et Saga :** publier des événements durables (idéalement avec outbox) et exécuter chaque étape de la Saga de façon asynchrone, avec commandes compensatoires, retries, déduplication, idempotence et suivi d’état. Cela améliore la résilience et la traçabilité mais n’offre toujours pas une transaction ACID globale.

## Difficultés de cohérence

Un échec après le débit mais avant le crédit crée un état partiel; les services peuvent être indisponibles, répondre lentement ou recevoir des retries en double. Il faut donc définir les états `PENDING/COMPLETED/FAILED`, appliquer des opérations idempotentes, compenser ou réconcilier, enregistrer les erreurs, et éviter d’annoncer le succès avant le résultat métier final.
