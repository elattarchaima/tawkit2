# Tawkit Desktop

Tawkit Desktop est une application de bureau universitaire destinée à l'affichage des informations relatives aux prières dans une mosquée. Elle présente l'heure, les dates grégorienne et hégirienne, les horaires des cinq prières, les comptes à rebours avant la prière et l'iqama, ainsi que les annonces et adhkar.

L'application comprend un écran principal destiné aux fidèles et un panneau d'administration protégé par mot de passe. La configuration est accessible depuis cet écran, avec le raccourci `Ctrl+Alt+A` ou le bouton `☰`.

## Fonctionnalités principales

### Écran des fidèles

- Affichage de l'heure en format 24 heures ou 12 heures.
- Affichage de la date grégorienne, du jour de la semaine et de la date hégirienne.
- Affichage du nom et de la ville de la mosquée.
- Cartes des prières affichées avec les horaires et les minutes d'iqama.
- Mise en évidence de la prochaine prière.
- Compte à rebours avant la prochaine prière.
- Compte à rebours avant l'iqama.
- Affichage d'une phase de prière en cours et d'adhkar après la prière.
- Défilement des annonces et bandeau de messages.
- Personnalisation des couleurs, de l'image de fond, de la police et des éléments visibles.

### Horaires des prières

- Calcul automatique des horaires à partir de la ville ou des coordonnées configurées.
- Utilisation des 49 villes du Maroc fournies par l'application ou des villes ajoutées dans l'administration.
- Calcul local basé sur `CalculPrieres` avec la méthode marocaine.
- Mise à jour facultative en arrière-plan depuis l'API Aladhan (`https://api.aladhan.com/v1/calendar/`).
- Conservation des horaires calculés si la connexion ou la réponse Internet est indisponible.
- Préservation des horaires saisis ou corrigés manuellement lors des recalculs.
- Gestion du lever du soleil, des corrections de prières, du Ramadan et de la prière du Joumou'a.

### Adhan et iqama

- Lecture de l'adhan pour les cinq prières.
- Fichier distinct pour l'adhan du Fajr.
- Fichiers MP3 fournis dans `src/main/resources/sons`.
- Possibilité de choisir un autre fichier sonore depuis l'administration.
- Réglage du volume et arrêt de l'adhan depuis l'écran.
- Réglage des minutes d'iqama pour chaque prière.
- Réglage de la durée d'affichage de la phase de prière.
- Bouton permettant de commencer la prière avant l'heure prévue de l'iqama.

### Annonces et adhkar

- Création, modification, activation et suppression de messages.
- Types disponibles : verset, hadith, invocation, annonce et adhkar.
- Ajout d'une source pour chaque message.
- Durée de rotation configurable entre 5 et 120 secondes.
- Mode bandeau défilant configurable.
- Les messages de type adhkar sont affichés après la prière.

### Administration

Le panneau d'administration contient les rubriques réellement présentes dans `AdminController` :

- Plein écran.
- Langue.
- Horaires des prières.
- Adhan et iqama.
- Mosquée.
- Annonces de la mosquée.
- Apparence.
- Son de l'adhan.
- Sauvegarde et restauration.
- Paramètres.
- Raccourcis.
- À propos.

### Sécurité

- Protection du panneau d'administration par identifiant et mot de passe.
- Mot de passe haché avec PBKDF2 avec HMAC SHA-256.
- Sel aléatoire enregistré séparément du hash.
- Mot de passe oublié avec une question secrète et une réponse secrète.
- Blocage temporaire après plusieurs erreurs lors de la récupération.

### Langues

- Arabe.
- Français.
- Anglais.

Les traductions sont chargées depuis les fichiers `messages.properties`, `messages_ar.properties` et `messages_en.properties` situés dans `src/main/resources/i18n`.

### Sauvegarde et restauration

- Export de toute la base SQLite dans un fichier `.db` avec `VACUUM INTO`.
- Import d'une sauvegarde sélectionnée depuis l'administration.
- Vérification minimale de la sauvegarde avant son import.
- Création automatique de `tawkit.db.avant-restauration` avant le remplacement de la base.

## Technologies

- Java 21 avec Maven Compiler Plugin : propriété `maven.compiler.release=21`.
- Swing pour l'interface desktop.
- Java2D pour le dessin de l'écran des fidèles.
- SQLite via `sqlite-jdbc` 3.45.1.0.
- JLayer 1.0.1 pour la lecture des fichiers MP3.
- JUnit Jupiter 5.10.2 pour les tests.
- Maven Surefire Plugin 3.2.5.
- Maven Exec Plugin 3.1.0 pour lancer `com.tawkit.App`.
- Maven Jar Plugin 3.3.0 pour produire le fichier JAR exécutable.

## Prérequis

- JDK 21 installé.
- Maven installé.

## Installation et lancement

```bash
git clone https://github.com/elattarchaima/tawkit2.git
cd tawkit2
mvn clean compile exec:java
```

La commande indique au plugin Maven d'exécuter la classe principale `com.tawkit.App`.

## Lancer les tests

```bash
mvn clean test
```

Le dépôt contient 20 classes de test Java dans `src/test/java`.

## Premier lancement

Au premier lancement, si aucun administrateur n'est enregistré, l'application ouvre l'assistant de configuration :

1. Choix de la langue : arabe, français ou anglais.
2. Saisie du nom de la mosquée.
3. Choix de la ville.
4. Création du compte administrateur avec un identifiant et un mot de passe.
5. Définition de la question secrète et de sa réponse pour la récupération du mot de passe.

Le mot de passe administrateur doit contenir au moins huit caractères. Après la validation, l'écran des fidèles s'affiche puis l'écran de connexion peut être ouvert pour entrer dans l'administration.

## Raccourcis clavier

La gestion des raccourcis est centralisée dans `Navigation.java` :

- `Ctrl+Alt+A` : ouvre ou ferme le panneau d'administration.
- `F11` : passe du mode plein écran au mode fenêtre et inversement.
- `Échap` : quitte le mode plein écran.
- `Échap` pendant l'adhan, panneau fermé : arrête l'adhan.
- `Espace` pendant l'adhan, panneau fermé : arrête l'adhan lorsqu'il ne provient pas d'un champ texte.
- Le bouton `☰` dans l'écran des fidèles ouvre ou ferme l'accès à l'administration.

## Architecture

### Paquetages

- `src/main/java/com/tawkit/model` : objets métier utilisés par l'application, notamment les horaires, les prières, les messages, la mosquée et les réglages.
- `src/main/java/com/tawkit/dao` : accès à SQLite et opérations de lecture ou d'écriture des données.
- `src/main/java/com/tawkit/service` : calcul des prières, horaires automatiques et Internet, authentification, récupération et services applicatifs.
- `src/main/java/com/tawkit/util` : hachage des mots de passe, dates hégiriennes et arabes, calcul des prières, internationalisation, villes et gestion du son.
- `src/main/java/com/tawkit/controller` : contrôleurs Swing qui relient les actions utilisateur aux services, aux DAO et aux vues.
- `src/main/java/com/tawkit/view` : affichage Swing et Java2D, thème et barre de fenêtre.
- `src/main/java/com/tawkit/exception` : exceptions d'authentification et de validation utilisées par les services.

### Fonctionnement général

Le point d'entrée `App` initialise le journal des erreurs, charge la langue, installe le thème, crée la fenêtre puis délègue la navigation à `Navigation`.

`Navigation` crée l'écran des fidèles avec `DisplayFrame` et son contrôleur `DisplayController`.

`DisplayController` exécute sa méthode `tick()` avec une minuterie Swing toutes les secondes. Cette méthode relit les horaires et les réglages, calcule les dates, les comptes à rebours, les phases de prière, puis met à jour `DisplayFrame`.

Les données sont chargées depuis SQLite par les DAO. `DisplayFrame` dessine ensuite l'état courant avec Swing et Java2D.

## Base de données

`DatabaseConnection` utilise `jdbc:sqlite:tawkit.db`. Le fichier `tawkit.db` est créé automatiquement à la racine du projet lors du premier accès à la base.

Les tables créées dans `DatabaseConnection.java` sont :

- `mosque` : informations de la mosquée, localisation et fuseau horaire.
- `prayer_schedule` : horaires des cinq prières, du lever du soleil, de la date et de la source pour chaque mosquée.
- `admin` : identifiant administrateur, hash du mot de passe et sel.
- `message` : annonces, versets, hadiths, invocations et adhkar actifs ou inactifs.
- `display_settings` : couleurs, thème, image de fond, taille de police et éléments visibles de l'écran.
- `ville` : villes disponibles pour les calculs de prière, avec leurs coordonnées.
- `app_option` : réglages applicatifs avancés enregistrés sous forme clé-valeur, notamment l'iqama, les corrections et les options sonores.
- `app_settings` : format de l'heure, langue et décalage de la date hégirienne.

Les clés étrangères sont activées et une période d'attente de cinq secondes est configurée si SQLite est occupée.

## Sécurité

Les mots de passe administrateur sont hachés avec l'algorithme `PBKDF2WithHmacSHA256`.

Les valeurs utilisées dans `PasswordHasher.java` sont :

- Itérations : 120 000.
- Taille de clé : 256 bits.
- Taille du sel : 16 octets.
- Encodage du sel et du hash : Base64.

Les champs de mot de passe sont manipulés comme des tableaux `char[]`. Les tableaux saisis ou temporaires sont effacés avec `Arrays.fill(..., ' ')` après leur utilisation dans les écrans de connexion, création, modification et récupération.

La récupération du mot de passe est gérée par `RecuperationService.java` :

- La question secrète est enregistrée avec le hash de sa réponse.
- La réponse est normalisée en supprimant les accents, les majuscules et les caractères non alphanumériques.
- Après cinq réponses incorrectes, une attente de quinze minutes est appliquée.
- L'identifiant administrateur doit correspondre à l'administrateur enregistré.
- Le nouveau mot de passe doit contenir au moins huit caractères.

## Répartition du travail

### Membre 1 : données et pages de contenu

- Membre : [Nom Prénom]
- `dao` et `model`.
- Pages Horaires, Annonces, Mosquée et Sauvegarde.

### Membre 2 : horaires et temps

- Membre : [Nom Prénom]
- Calcul des prières, villes et horaires automatiques.
- Horaires Internet et dates hégiriennes.
- `DisplayController`, adhan et iqama.

### Membre 3 : écran, son et langues

- Membre : [Nom Prénom]
- `DisplayFrame`, `Theme`, son et `I18n`.
- Pages Son, Apparence et Langue.

### Membre 4 : administration, sécurité et intégration

- Membre : [Nom Prénom]
- `App`, `Navigation`, `AdminController` et assistant de configuration.
- Connexion, Paramètres, `PasswordHasher`, `DatabaseAuthService` et `RecuperationService`.
- `pom.xml` et tests.

## Licence

Projet universitaire.

Les fichiers audio de l'adhan présents dans `src/main/resources/sons` doivent être des enregistrements que l'équipe possède le droit de partager.
