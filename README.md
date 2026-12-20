# DentalSoft · Gestion d’un cabinet dentaire

Application pédagogique Swing, JDBC et Maven. Données fictives exclusivement. Le point d’entrée est `ma.dentalsoft.DentalSoftApplication`.

## Interface moderne

Après connexion, la vue d’ensemble présente les indicateurs accessibles, les raccourcis et, pour les profils concernés, un agenda sur sept jours. Choisir un jour puis Ouvrir pour voir sa liste. La flèche circulaire recharge les données. Faire défiler le menu de gauche pour retrouver les outils de gestion. Sélectionner une ligne pour activer les actions associées. Les dates des formulaires restent au format AAAA-MM-JJ.

Dans le dossier Demo, les boutons Médecin, Accueil et Admin préremplissent les identifiants fictifs. Le paramètre demo.samples=true ajoute une journée fictive dans la base temporaire uniquement. Le passer à false pour retrouver le jeu minimal des tests. Le paramètre est ignoré en mode MySQL.

## Lancement

1. Installer un JDK et Maven 3.9. Le projet cible Java 17 et a été compilé sous JDK 25. Le guide du professeur indique JDK 27 pour le JAR de référence. Refaire la vérification sur la version demandée en séance.
2. À la racine du projet, exécuter `mvn clean package`. Les tests travaillent en mémoire. La première compilation peut nécessiter l’accès à Maven Central.
3. Lancer `java -jar target/DentalSoft.jar`. Dans l’archive exécutable, double-cliquer sur `Demarrer.cmd` ou lancer `java -jar DentalSoft.jar` depuis le dossier de démonstration.
4. Sans configuration externe, la base H2 est créée en mémoire à chaque lancement. Toutes les saisies de ce mode disparaissent à la fermeture. Un fichier explicite peut être passé en argument, par exemple `java -jar target/DentalSoft.jar ./application.properties`.

| Identifiant | Mot de passe de démonstration | Espace |
|---|---|---|
| admin | Demo-2026! | Comptes, rôles et cabinet |
| accueil | Demo-2026! | Patients, rendez-vous, attente et caisse |
| medecin | Demo-2026! | Administration des patients, soins, documents, caisse et charges |

Les commandes portant sur un élément nécessitent de sélectionner une ligne. Les dossiers, médecins et consultations sont présentés avec leur numéro. Les champs marqués d’un astérisque sont obligatoires. Pour modifier un élément, choisir la ligne et le bouton **Modifier**. Le filtre agit sur toutes les lignes chargées. Le tri par en-tête s’applique à la page affichée de 25 lignes. Le bouton Actualiser recharge les données. Pour l’agenda et le pilotage, choisir deux dates incluses puis actualiser.

## Persistance MySQL

Utiliser une instance de développement MySQL 8.0.16 ou ultérieure et vérifier que la base `dentalsoft_equipe4` est absente. Importer `schema.sql` une seule fois en arrêtant à la première erreur, par exemple avec `SOURCE C:/chemin/schema.sql` dans le client MySQL. Ce script initialise 20 tables, deux vues et des exemples. Aucune migration des anciennes tables. Ne pas forcer une réexécution. Prévoir un compte de développement limité à cette base avec SELECT, INSERT, UPDATE et DELETE.

Copier `application.properties.example` vers `application.properties` dans le répertoire de lancement. Remplacer la valeur demo par l’URL MySQL indiquée en commentaire et renseigner dataSource.user et dataSource.pass. Conserver un seul paramètre de chaque nom. Ne jamais publier le fichier local. Changer les mots de passe de démonstration sur toute installation persistante. Les comptes fictifs et la base embarquée sont destinés à un poste de TP.

## Organisation du code

Les classes initiales du dépôt et leurs tests sont conservés. L’ancien aperçu CabinetPreview et son accès aux six tables ne sont plus le chemin de lancement. Le nouveau flux dans `src/main/java/ma/dentalsoft/clinic` partage les couches entre modules.

- **Contrats et données** — Contracts définit User, Row, Input, Command et Page, ainsi que Repository, ModuleService et ClinicService. Les entités initiales restent dans domain. Les écrans utilisent des projections Row et des commandes Input.
- **Configuration et services** — DentalSoftApplication assemble Database, Clinic et DesktopView. Clinic charge les modules présents, contrôle les droits et exécute chaque opération sur une connexion transactionnelle. Les modules enregistrent leurs cas d’utilisation dans pages(). Leurs méthodes internes portent les validations et choisissent les requêtes.
- **Persistance** — JdbcRepository centralise les requêtes préparées, le mapping, les clés générées et les erreurs. Database assure commit et rollback. Les vues n’exécutent aucune requête.
- **Interface** — DesktopView construit menus, formulaires, modèles de table et aperçus. Controller exécute les appels en arrière-plan avec SwingWorker. L’impression passe par le dialogue du système.
- **Tests** — BaseTest vérifie la navigation des rôles. Les tests spécialisés exercent les opérations métier. Après intégration des quatre modules, lancer `java -cp target/DentalSoft.jar verification/Parcours.java` depuis la racine avec un JDK. Ce scénario utilise par défaut une base H2 neuve.

## Décisions et limites

La répartition est proposée pour quatre personnes. Les exemples de pourcentages, tickets et fusions des supports ne constituent pas des résultats du groupe. Les modules reprennent les principes de DentalPro avec une implémentation adaptée au dépôt DentalSoft. Les mots de passe sont hachés avec PBKDF2-HMAC-SHA256, sel aléatoire et 600 000 itérations.

La matrice de la page 6 et RG-02 divergent sur la caisse. Cette version suit RG-02 et BF-28 à BF-34. Le médecin dispose des opérations de caisse, la secrétaire voit les agrégats du pilotage et les pièces financières. Le détail des dépenses, les observations, les ordonnances et les certificats restent réservés au médecin. Un compte peut cumuler les rôles. Après un changement de droits, se reconnecter. Un administrateur ne peut pas retirer son propre accès.

Le dossier est créé avec un médecin référent. Un rendez-vous en conflit avec une indisponibilité doit être déplacé avant blocage. Une consultation avec rendez-vous exige une arrivée enregistrée. Les documents sont créés après clôture par le médecin auteur. Les tarifs des actes sont copiés à la saisie. Une facture annulée conserve son numéro et l’unicité par consultation. Les références de paiement protègent les relances de la même commande. Deux nouvelles commandes volontaires ont deux références différentes.

Cette version est un projet de cours. Les essais ne couvrent ni une exploitation avec données médicales réelles, ni l’impression physique, ni un déploiement multi-postes. Pour un volume important, déplacer la recherche et la pagination côté SQL. Les jeux de démonstration H2 et MySQL sont séparés. Maintenir demo.sql en cohérence avec schema.sql.

For this version use schema.sql at the repository root. The previous SQL files in src/main/resources are retained for the original project.
