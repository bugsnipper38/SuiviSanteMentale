# Vérification de livraison — 19 décembre 2026

Cette livraison suit le **dernier script fourni** : classes du modèle et dépendances renommées en français, base et colonnes françaises conservées.

## Résultats

| Contrôle | Résultat |
| --- | --- |
| Compilation Maven, JDK 21 | Réussie, 53 sources Java |
| `mvn test` | 19 tests réussis, 0 échec, 0 erreur |
| Base créée avec `schema_original.sql` sur MySQL 8.0.46 local | 36 contrôles réussis |
| Contrôleurs, FXML, filtres, CSV et rappels | 20 contrôles réussis |
| Connexions JDBC tentées sur le thread JavaFX pendant les essais | 0 |
| Schéma SQL original | Conservé à l’identique |
| Requêtes et libellés de résultats des six DAO | Identiques à ceux du projet initial |

## Base MySQL

Les essais ont utilisé une instance temporaire MySQL 8.0.46, sur le port 13316, dans le répertoire de travail de vérification. La base personnelle habituelle n’a pas été migrée ou renommée.

Une nouvelle base de test a été créée en exécutant `schema_original.sql`. Les contrôles vérifient les noms français des colonnes, les contraintes d’origine, les six DAO et leurs opérations de création, lecture, modification et suppression. Les recherches par date, utilisateur, période et activation, ainsi que les jointures et `ON DELETE SET NULL`, sont aussi exécutées.

Le code MySQL de doublon reste 1062 et sa traduction en `DuplicateException` est vérifiée. Le compte démo est ensuite créé ; 30 humeurs, 4 habitudes, 120 suivis, 3 rappels actifs et l’alerte d’humeur basse sont contrôlés. Un second lancement conserve exactement les mêmes lignes et identifiants.

L’environnement de test interrompait certaines négociations TLS 1.3 de Java. La connexion de vérification a utilisé TLS 1.2 avec `sslMode=REQUIRED`. Ce réglage concerne uniquement le programme de vérification et n’a pas été ajouté à `bd.properties`.

## Interface et fonctions avancées

Le vrai `FXMLLoader` charge les neuf pages et le contenu FXML du toast. Les essais utilisent les vrais contrôleurs, services et DAO sur une base H2 temporaire compatible MySQL, extérieure au projet livré. Un pilote de contrôle refuse toute connexion tentée depuis le thread JavaFX.

Les contrôles couvrent :

- combinaison de la recherche et du score, sans connexion supplémentaire ;
- réinitialisation du journal et recherches locales des habitudes et rappels ;
- export du nombre exact de lignes affichées et de toutes les rubriques statistiques ;
- création d’une alerte liée à un rappel arrivé à l’heure ;
- affichage du toast et disparition après six secondes ;
- absence de doublon au tick suivant et après redémarrage du notificateur ;
- déconnexion, arrêt des rappels et rejet d’un résultat asynchrone tardif ;
- chargement des pages et absence d’exception JavaFX non traitée.

Les images du graphe de scène JavaFX ont été examinées en taille normale et à la taille minimale 980 × 640. Les captures fournies dans `docs/screenshots` utilisent des données fictives.

## Portée et limites des vérifications

- L’assistant de renommage d’IntelliJ n’a pas pu être utilisé : son lancement n’a pas fourni de projet pilotable et a signalé « Cannot start the IDE ». Le renommage a donc été appliqué aux fichiers, imports et références, puis validé par compilation, comparaison des sources et essais. Les champs et accesseurs sont conservés.
- Le dialogue natif `FileChooser` n’a pas été piloté automatiquement. La méthode d’export appelée après ce dialogue a été exécutée avec un fichier de test, et son résultat a été contrôlé.
- Les durées de 30 secondes et 30 minutes sont configurées dans le notificateur ; les essais déclenchent aussi un tick directement pour vérifier les doublons. Aucun essai continu de 30 minutes n’a été réalisé.
- La rotation réelle après plusieurs mégaoctets de journaux n’a pas été forcée. Le `FileHandler` est configuré pour trois fichiers de 1 Mio ; les journaux et les événements d’export et de rappels ont été observés.
- H2 et les programmes de vérification MySQL/JavaFX ne font pas partie des dépendances ou du code livré. Les deux seuls fichiers de tests du projet sont les tests JUnit de CSV et de filtres.

## Environnement de compilation

### Correction du lancement IntelliJ

Une configuration partagée `.run/Suivi_sante_mentale.run.xml` lance `application.Launcher` avec le module Maven `mental-health-tracking`. Un essai séparé sur le classpath Java, sans option de module JavaFX ajoutée, a ouvert l’écran de connexion et s’est arrêté proprement (`LAUNCHER_CLASSPATH_LOGIN_OK`). Les deux classes `Launcher` et `MentalHealthApplication` restent nécessaires.

Une ancienne copie imbriquée de 34 sources a été déplacée hors du premier projet, en sauvegarde locale. Le projet conservé contient les 53 sources de la version finale. Le ZIP corrigé est contrôlé pour contenir un seul `pom.xml`, aucune copie de projet imbriquée et une configuration de base d’exemple sans secret.

La phase complète Maven a utilisé un adaptateur local ECJ compatible Java 21, car javac rencontrait une restriction d’accès aux archives dans l’environnement Windows de vérification. Toutes les sources du projet sont compilées. Le `pom.xml` livré utilise le compilateur Maven standard et ne dépend pas de cet adaptateur. Les tests JUnit sont exécutés par Surefire 3.2.5.

Les composants de test manquants ont été récupérés depuis Maven Central. Aucun composant applicatif supplémentaire n’a été ajouté ; JUnit est en portée `test`.

## Fichiers

`FICHIERS.txt` donne l’inventaire complet, les nouveaux chemins, les fichiers modifiés et les anciens chemins des classes renommées. Les 23 renommages concernent les six modèles, les douze DAO et les cinq services. Les contrôleurs conservent leur nom, ainsi que `StatisticsService` et `Validation`.

Les dossiers de compilation, les journaux d’exécution, les bases temporaires et les outils de vérification sont exclus du ZIP. `bd.properties` reprend le fichier d’exemple de l’archive initiale ; la configuration personnelle du projet initial est laissée intacte.
