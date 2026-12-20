# Suivi de santé mentale

Application JavaFX 21 pour tenir un journal d’humeur, suivre ses habitudes, gérer les rappels et consulter ses statistiques. Les opérations passent par les services et les DAO JDBC.

**La base reste intégralement en français.** Les classes Java du modèle et leurs DAO portent désormais les noms des entités françaises. Les champs, accesseurs, méthodes et commentaires restent en anglais. Les contrôleurs conservent leurs noms.

## Écrans

- Connexion et inscription, avec validation et erreurs dans le formulaire.
- Journal d’humeur : saisie, modification, suppression, période, recherche et export.
- Habitudes : création, modification, activation et suivi quotidien.
- Rappels : horaires, activation, recherche et notifications dans l’application.
- Alertes : filtre, marquage comme lue, suppression et badge des non lues.
- Statistiques : moyennes, tendance, courbe, meilleurs et pires jours, taux par habitude.
- Profil : nom, courriel, changement de mot de passe et suppression du compte.

![Journal d’humeur et filtres](docs/screenshots/journal.png)

![Statistiques](docs/screenshots/statistiques.png)

![Notification de rappel](docs/screenshots/notification.png)

Les captures utilisent uniquement des données fictives.

## Prérequis

- JDK 21.
- Maven 3.9, ou Maven intégré à IntelliJ.
- MySQL 8 en cours d’exécution.

Les dépendances applicatives existantes sont conservées : JavaFX, MySQL Connector/J et BCrypt. Seul JUnit 5 est ajouté pour les tests, avec la portée Maven `test`.

## Base de données

Pour une nouvelle base, ouvrir `schema_original.sql` dans MySQL Workbench et l’exécuter. Le script crée `suivi_sante_mentale` et les six tables françaises.

Pour une base déjà créée avec ce schéma, conserver les tables et les données existantes. Aucun script de migration ni schéma anglais n’est nécessaire ou fourni.

| Classe Java du modèle | Table MySQL |
| --- | --- |
| `Utilisateur` | `utilisateur` |
| `EntreeHumeur` | `entree_humeur` |
| `Habitude` | `habitude` |
| `SuiviHabitude` | `suivi_habitude` |
| `Rappel` | `rappel` |
| `Alerte` | `alerte` |

Les noms de colonnes restent ceux du schéma d’origine : `nom`, `mot_de_passe_hash`, `date_saisie`, `commentaire`, `utilisateur_id`, etc. Par exemple, `EntreeHumeur.getEntryDate()` correspond à la colonne `date_saisie`.

## Configuration MySQL

Le fichier de configuration est `src/main/resources/bd.properties`. Le livrable conserve la configuration d’exemple de l’archive d’origine ; aucun mot de passe personnel n’est inclus.

```properties
db.url=jdbc:mysql://localhost:3306/suivi_sante_mentale?serverTimezone=Europe/Paris&characterEncoding=UTF-8
db.username=root
db.password=REPLACE_LOCALLY
```

Remplacer localement les valeurs par les identifiants de votre connexion MySQL Workbench. Dans `DatabaseConnection`, les clés restent `db.url`, `db.username` et `db.password`.

Le chargeur existant accepte aussi un fichier externe avec l’option JVM `-Ddb.config=C:/chemin/bd.local.properties`. Cette option peut être ajoutée aux options VM de la configuration IntelliJ de `Launcher` ou de `DemoDataSeeder`. Ne pas inclure de secret dans un dépôt ou une archive partagée.

## Lancement dans IntelliJ

1. Ouvrir le dossier qui contient `pom.xml`.
2. Charger le projet Maven et choisir le JDK 21.
3. Configurer MySQL comme indiqué ci-dessus.
4. Dans la liste des configurations en haut d’IntelliJ, choisir **Suivi de sante mentale**, puis cliquer sur Run. La configuration partagée dans `.run/` lance `application.Launcher`.

Le projet contient deux classes de démarrage complémentaires : `Launcher` porte le `main`, tandis que `MentalHealthApplication` décrit l’application JavaFX. Conserver les deux et lancer `Launcher`. Lancer directement `MentalHealthApplication` avec une configuration Java ordinaire peut afficher « JavaFX runtime components are missing ».

L’archive contient un seul dossier projet. Lors de l’extraction, choisir un dossier parent vide pour obtenir une seule arborescence `SuiviSanteMentale-JavaFX-Final/src`. Éviter d’extraire une nouvelle copie à l’intérieur du projet déjà ouvert.

Depuis le terminal du projet :

```bash
mvn compile
mvn javafx:run
```

Le premier écran est celui de connexion. Un compte personnel se crée depuis l’inscription. Aucune donnée démo n’est insérée automatiquement au lancement de l’interface.

## Compte de démonstration

Dans IntelliJ, ouvrir `outil/DemoDataSeeder.java`, puis clic droit et **Run DemoDataSeeder.main()**. La configuration de connexion doit être renseignée auparavant.

- Courriel : `demo@example.com`
- Mot de passe : `Demo2026!`
- Nom : `Compte démo`

Le programme crée 30 jours d’humeurs, 4 habitudes, 120 suivis quotidiens, 3 rappels actifs et des alertes. Une série de trois jours d’humeur basse déclenche la règle automatique existante.

Un deuxième lancement n’ajoute rien si le compte démo s’authentifie déjà. Si ce courriel appartient à un compte avec un autre mot de passe, le programme s’arrête. Si l’initialisation échoue après avoir créé un nouveau compte, il tente de retirer uniquement ce compte nouvellement créé et ses données partielles, via les services.

## Fonctions avancées

### Export CSV

Le bouton du journal exporte exactement les entrées affichées, en tenant compte de la période, du texte recherché et du score. Le bouton des statistiques exporte les moyennes sur 7 et 30 jours, la tendance, les meilleurs et pires jours et les taux par habitude pour la période chargée.

Les fichiers utilisent UTF-8 avec BOM, le séparateur `;` et les guillemets CSV doublés. Les cellules pouvant être interprétées comme des formules sont préfixées par une apostrophe. L’export ne modifie pas les données enregistrées en base.

### Recherche

Le journal combine recherche dans le commentaire et score. Les habitudes se recherchent par nom, les rappels par titre. Ces recherches filtrent les données déjà chargées avec `FilteredList` et ne déclenchent pas de nouvelle requête. Le tri des colonnes reste disponible. Le bouton de réinitialisation du journal remet aussi la période par défaut sur 30 jours.

### Notifications des rappels

`ReminderNotifier` démarre après connexion dans l’écran principal. Une `Timeline` vérifie les rappels actifs toutes les 30 secondes. Un rappel est pris en compte à son heure ou pendant la minute suivante, y compris au passage de minuit.

Une alerte est enregistrée avec le rappel lié, un toast apparaît en bas à droite pendant six secondes et le badge est actualisé. Un ensemble en mémoire et la recherche du même message dans les alertes évitent les doublons, y compris après un redémarrage du notificateur.

Les alertes automatiques sont aussi vérifiées au démarrage du notificateur et toutes les 30 minutes. Tous les appels aux services sont exécutés par `Async.run`. À la déconnexion, la minuterie et les toasts s’arrêtent, la session est vidée et les résultats tardifs sont ignorés.

### Journaux

`AppLogger` utilise `java.util.logging`, avec sortie console et rotation de trois fichiers de 1 Mio. Le motif `logs/app.log` de `FileHandler` produit `app.log.0` pour le fichier courant, puis `app.log.1` et `app.log.2`. L’encodage est UTF-8 et chaque événement contient la date, le niveau, la classe et le message.

Les connexions, déconnexions, opérations de données, exports, rappels déclenchés et erreurs asynchrones sont journalisés. Le mot de passe et son hachage ne sont jamais passés aux appels de journalisation. Les tentatives de connexion mentionnent uniquement le courriel. Le dossier `logs/` est ignoré par Git.

## Architecture

| Package | Rôle |
| --- | --- |
| `modele` | Les six entités, avec champs et accesseurs anglais. |
| `dao` | Interfaces et implémentations JDBC : `UtilisateurDaoJdbc`, `EntreeHumeurDaoJdbc`, `HabitudeDaoJdbc`, `SuiviHabitudeDaoJdbc`, `RappelDaoJdbc`, `AlerteDaoJdbc`. SQL et colonnes français conservés. |
| `service` | `UtilisateurService`, `HumeurService`, `HabitudeService`, `RappelService`, `AlerteService`, `StatisticsService` et `Validation`. Règles métier existantes. |
| `controller` | Actions des écrans et filtres ; aucune requête SQL. |
| `ui` | Tâches, messages, confirmations et notifications. |
| `session` | Compte connecté et services associés. |
| `outil` | Connexion, BCrypt, CSV, filtres purs, journaux et initialisation démo. |
| `application` | Lancement et cycle de vie JavaFX. |

Les boîtes de dialogue utilisent explicitement `javafx.scene.control.Alert`.

## Tests

```bash
mvn compile
mvn test
```

Les tests JUnit de `CsvExporterTest` et `FiltersTest` n’utilisent ni JavaFX ni MySQL. Ils vérifient le format CSV, les caractères spéciaux, la protection des cellules, les erreurs d’écriture et la combinaison des filtres.

Le détail des vérifications de livraison et la liste des fichiers figurent dans `VERIFICATION.md` et `FICHIERS.txt`.

## Limites connues

- Les notifications demandent une session connectée et l’application ouverte. Un rappel retardé de plus d’une minute, par exemple après une mise en veille, n’est pas rattrapé.
- Les toasts appartiennent à la fenêtre JavaFX ; aucun service Windows permanent n’est installé.
- Deux instances indépendantes déclenchant simultanément le même rappel peuvent encore créer un doublon : la vérification du message et sa création ne sont pas une transaction unique. La logique métier et le schéma existants sont conservés.
- Les moyennes sont calculées sur les jours saisis. Les taux d’habitude prennent tous les jours de la période ; une série terminant aujourd’hui vaut zéro si aujourd’hui n’est pas réalisé.
- Un compte sans humeur n’a pas de dernière date de saisie : la règle d’absence existante ne produit pas d’alerte pour ce cas. Les anciennes alertes restent historiques.
- Le service d’humeur enregistre l’entrée avant de vérifier les alertes. En cas d’erreur après enregistrement, actualiser avant de recommencer.
