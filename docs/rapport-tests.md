# Rapport de tests — Tawkit Desktop

**Projet :** Tawkit Desktop (Java 21, Swing, SQLite JDBC, Maven, JUnit 5)  
**Date du rapport :** 2026-12-24  

---

## 1. Synthèse des tests unitaires automatisés (`mvn clean test`)

| Classe de test | Package | Nombre de tests | Résultat | Ce qui est vérifié |
|---|---|---:|---|---|
| `PasswordHasherTest` | `com.tawkit` | 3 | Réussi (3/3) | Hachage PBKDF2, sel aléatoire unique, vérification bon/mauvais mot de passe |
| `PrayerServiceTest` | `com.tawkit.service` | 10 | Réussi (10/10) | Prochaine prière du jour, temps restant, passage au Fajr du lendemain après Icha, fenêtre de prière de 10 minutes puis retour au normal, validation d'horaires incomplets/absents, gestion changement d'heure Maroc (`Africa/Casablanca`) |
| `DatabaseAuthServiceTest` | `com.tawkit.service` | 5 | Réussi (5/5) | Création premier admin, refus doublon/champs invalides, connexion, déconnexion, changement de mot de passe |
| `InMemoryAuthServiceTest` | `com.tawkit.service` | 6 | Réussi (6/6) | Création, messages d'erreur génériques, validation, connexion/déconnexion, changement de mot de passe |
| `ArabicDateHelperTest` | `com.tawkit.util` | 3 | Réussi (3/3) | Date grégorienne en arabe (mois marocains), date hégirienne en arabe, nom arabe des villes du Maroc |
| `HijriDateHelperTest` | `com.tawkit.util` | 2 | Réussi (2/2) | Conversion date grégorienne vers date hégirienne en français, refus date nulle |
| `PrayerScheduleAndSettingsTest` | `com.tawkit.model` | 3 | Réussi (3/3) | Règle `Fajr < Dohr < Asr < Maghrib < Icha`, valeurs par défaut de `DisplaySettings` |
| `HorairesEffectifsTest` | `com.tawkit.service` | 6 | Réussi (6/6) | Heure d'été, ± minutes par prière, Icha +30 min en Ramadan, Joumou'a le vendredi, correction refusée si elle casse l'ordre, options enregistrées puis relues |
| `SauvegardeControllerTest` | `com.tawkit.controller` | 2 | Réussi (2/2) | Une sauvegarde invalide est refusée ; une base avec les tables et un administrateur est acceptée |
| `I18nTest` | `com.tawkit.util` | 3 | Réussi (3/3) | Les fichiers français, arabe et anglais ont les mêmes textes ; choix de la langue (code inconnu = français) ; textes avec valeurs |
| `CalculPrieresTest` | `com.tawkit.util` | 5 | Réussi (5/5) | Horaires calculés comparés à une autre bibliothèque d'astronomie (Rabat, Al Hoceima, Dakhla ; ±2 min) ; méthode Maroc ; Asr hanafite ; Icha Oumm al-Qoura ; recherche des villes |
| `RecuperationServiceTest` | `com.tawkit.service` | 2 | Réussi (2/2) | Mot de passe oublié : bonne réponse (majuscules, accents et tirets ignorés) change le mot de passe ; mauvaise réponse, identifiant inconnu, mot de passe trop court refusés ; réponse chiffrée |
| `TexteBilingueTest` | `com.tawkit.util` | 2 | Réussi (2/2) | Messages affichés dans une seule langue (arabe, français ou anglais) ; source en arabe ; annonce d'accueil traduite ; message écrit dans une seule langue gardé tel quel |
| `HorairesInternetTest` | `com.tawkit.service` | 3 | Réussi (3/3) | Lecture d'une réponse de l'API Aladhan (JSON) ; adresse demandée avec les réglages du Maroc (19°, 17°, +5 min) ; réponse trop différente du calcul refusée |
| `VillesTest` | `com.tawkit.util` | 1 | Réussi (1/1) | Ville ajoutée par l'administrateur trouvée par son nom (sans accents ni tirets) ou son nom arabe ; les villes fournies restent |
| `SonTest` | `com.tawkit.util` | 1 | Réussi (1/1) | Adhan relancé pendant la lecture : une seule voix ; après l'arrêt, plus aucune lecture |
| `PasswordHasherTest` | `com.tawkit.util` | 3 | Réussi (3/3) | Bon mot de passe accepté, faux refusé ; même mot de passe avec deux sels → deux hash différents ; même mot de passe et même sel → même hash |
| `LocalisationTest` | `com.tawkit.service` | 3 | Réussi (3/3) | Lecture des réponses des deux services de géolocalisation (ipwho.is, ipapi.co) ; ville la plus proche à moins de 30 km ; position loin de toute ville → coordonnées gardées |
| **Total** | | **63** | **63 réussis, 0 échec** | Exécution complète via `mvn clean test` |

> **Test console DAO :** `src/test/java/com/tawkit/MainTest.java` est placé dans `src/test/java/com/tawkit/` et couvre les opérations CRUD de `MosqueDAO`, `PrayerDAO`, `AdminDAO`, `MessageDAO` et `SettingsDAO` sur `tawkit.db`.

---

## 2. Scénarios de tests fonctionnels (T-01 à T-30 — Chapitre 12)

Les scénarios ci-dessous recensent les vérifications fonctionnelles et techniques du cahier des charges (Display, Horaires, Mosquée, Messages, Personnalisation, Paramètres, Authentification et Enchaînement).

### A. Lancement, authentification et navigation (T-01 à T-06)

| ID | Scénario | Exigence | Méthode de vérification | Statut |
|---|---|---|---|---|
| **T-01** | Premier lancement sans administrateur : ouverture de l'assistant de configuration initiale | EF-A06 | Inspection `Navigation.demarrer()` + `SetupController` | Couvert (à valider en démonstration sur base vierge) |
| **T-02** | Création du premier administrateur et enregistrement de la mosquée (nom, ville) | EF-A06, RG-05 | `DatabaseAuthServiceTest` + `SetupController` | Automatisé (service) / IHM prête |
| **T-03** | Lancement ultérieur avec administrateur existant : ouverture directe du Display en plein écran | EF-D01 | `Navigation.demarrer()` + test lancement `mvn clean compile exec:java` | Vérifié au démarrage |
| **T-04** | Raccourci `Ctrl+Alt+A` depuis le Display : sortie du plein écran et ouverture de la connexion | EF-A01 | `Navigation.installerRaccourci()` (`KeyCodeCombination`) | Implémenté (test clavier IHM manuel requis) |
| **T-05** | Connexion avec identifiants valides / invalides (message d'erreur générique, mot de passe en `char[]`) | EF-A02, EF-A03 | `DatabaseAuthServiceTest`, `PasswordHasherTest`, `LoginController` | Automatisé (service) |
| **T-06** | Déconnexion depuis l'administration : retour au Display plein écran avec rafraîchissement des données | EF-T04 | `AdminController.onDeconnexion()` -> `Navigation.afficherDisplay()` | Implémenté (test IHM manuel requis) |

### B. Écran d'affichage fidèles — Display (T-07 à T-13)

| ID | Scénario | Exigence | Méthode de vérification | Statut |
|---|---|---|---|---|
| **T-07** | Affichage de l'horloge temps réel (formats 24h et 12h) | EF-D01, EF-A33 | `DisplayController.tick()` + `DisplayFrame.setClock()` | Implémenté + lancement vérifié |
| **T-08** | Affichage des dates grégorienne, jour de la semaine et hégirienne (avec décalage ±2 jours) | EF-D02, EF-A37 | `HijriDateHelperTest` + `DisplayController.tick()` | Automatisé (`HijriDateHelper`) + Display |
| **T-09** | Lecture et affichage des 5 horaires du jour depuis SQLite (ou `--:--` si absents) | RG-03 | `DisplayController.tick()` + `PrayerDAO.findByDate()` | Implémenté |
| **T-10** | Calcul de la prochaine prière et du compte à rebours en journée | RG-04, EF-D14 | `PrayerServiceTest.determineLaProchainePriere`, `calculeLeTempsRestantAvantLaProchainePriere` | Automatisé (9 tests `PrayerServiceTest`) |
| **T-11** | Bascule vers le Fajr du lendemain après Icha et mise en évidence de la carte | EF-D17, RG-04 | `PrayerServiceTest.passeAuFajrDuLendemainApresIcha` + `DisplayFrame.highlight()` | Automatisé (service) + Display |
| **T-12** | Rotation des invocations et messages actifs + bascule automatique en mode « Prière en cours » pendant 10 minutes avec invocation dédiée puis retour au normal | EF-D23, EF-D24, RG-07 | `PrayerServiceTest.detecteFenetreDePriereDeDixMinutesPuisRevientAuNormal` + `DisplayController` + `DisplayFrame.showPrayerMode()` | Automatisé (service) + Display |
| **T-13** | Masquage automatique du bandeau si aucun message actif ou si `show_messages = 0` | EF-D25 | `DisplayFrame.setMessage()` (`setManaged(false)`) | Implémenté |

### C. Gestion des horaires et de la mosquée (T-14 à T-19)

| ID | Scénario | Exigence | Méthode de vérification | Statut |
|---|---|---|---|---|
| **T-14** | Consultation des horaires filtrés par mois | EF-A09 | `HorairesController.afficherMois()` + `PrayerDAO.findByMonth()` | Implémenté |
| **T-15** | Ajout et modification d'une journée d'horaires (unicité par date, source `MANUAL`/`CORRECTED`) | RG-01 | `HorairesController.onEnregistrer()` + `PrayerDAO` | Implémenté |
| **T-16** | Validation format `HH:MM` et ordre strict `Fajr < Dohr < Asr < Maghrib < Icha` | EF-A13, RG-02 | `PrayerScheduleAndSettingsTest` + `HorairesController.lireFormulaire()` | Automatisé (modèle) + contrôleur |
| **T-17** | Suppression d'un horaire après confirmation | EF-A11 | `HorairesController.onSupprimer()` | Implémenté |
| **T-18** | Modification des informations de la mosquée (nom 2–100 car., ville obligatoire) | EF-A16, EF-A17 | `MosqueeController` + `MosqueDAO` | Implémenté |
| **T-19** | Option d'affichage du nom de la mosquée sur le Display (`show_mosque_name`) | EF-A19 | `MosqueeController` -> `SettingsDAO` -> `DisplayFrame.setMosque()` | Implémenté |

### D. Gestion des messages religieux (T-20 à T-24)

| ID | Scénario | Exigence | Méthode de vérification | Statut |
|---|---|---|---|---|
| **T-20** | Ajout d'un message (`VERSE`, `HADITH`, `INVOCATION`, `ANNOUNCEMENT`) en base | EF-A27 | `MessagesController.onEnregistrer()` -> `MessageDAO.save()` | Implémenté |
| **T-21** | Validation : texte non vide ≤ 500 car., source obligatoire pour Verset et Hadith | EF-A27 | `MessagesController.valider()` (`ValidationException`) | Implémenté |
| **T-22** | Modification et activation/désactivation sans suppression | EF-A28, EF-A30, RG-07 | `MessagesController.onBasculer()` -> `MessageDAO.update()` | Implémenté |
| **T-23** | Suppression d'un message après confirmation | EF-A29 | `MessagesController.onSupprimer()` -> `MessageDAO.delete()` | Implémenté |
| **T-24** | Modification de la durée d'affichage des messages (5 à 120 s) dans `display_settings.message_duration` | EF-A31 | `MessagesController.onEnregistrerDuree()` -> `SettingsDAO` | Implémenté |

### E. Personnalisation, paramètres et persistance (T-25 à T-30)

| ID | Scénario | Exigence | Méthode de vérification | Statut |
|---|---|---|---|---|
| **T-25** | Choix du thème (`SOMBRE` / `CLAIR`) et couleurs `#RRGGBB` avec aperçu en direct | EF-A20, EF-A25 | `PersonnalisationController` + `DisplaySettings` | Implémenté |
| **T-26** | Sélection de la taille de texte (`PETIT`, `MOYEN`, `GRAND`) et adaptation plein écran | ENF-20, ENF-21 | `PersonnalisationController` + `DisplayFrame.applyScale()` | Implémenté |
| **T-27** | Import d'image de fond (PNG/JPG ≤ 5 Mo), copie dans `~/.tawkit/images/` et suppression | EF-A22 | `PersonnalisationController.onChoisirImage()`, `copierImageDansApplication()` | Implémenté |
| **T-28** | Visibilité des éléments (`show_gregorian_date`, `show_hijri_date`, `show_weekday`, `show_countdown`, `show_messages`) | EF-A23 | `DatabaseConnection` + `SettingsDAO` + `DisplayFrame` | Automatisé (modèle défauts) + DAO |
| **T-29** | Restauration des réglages d'affichage par défaut | EF-A26 | `PersonnalisationController.onRestaurer()` -> `DisplaySettings.resetDefaults()` | Automatisé (modèle) + contrôleur |
| **T-30** | Changement de mot de passe administrateur et paramètres généraux (`time_format`, `hijri_offset`) | EF-A05, EF-A33, EF-A37 | `DatabaseAuthServiceTest`, `ParametresController` + `SettingsDAO` | Automatisé (service) + contrôleur |
| **T-31** | Localisation automatique : position détectée par Internet, ville la plus proche, horaires recalculés, avertissement si le fuseau horaire du PC ne correspond pas | — | `Localisation`, `HorairesController.onDetecterPosition()` | Automatisé (`LocalisationTest`) + E2E |

---

## 3. Vérification de bout en bout de l'application réelle (2026-12-07)

> **Interface Swing.** À la demande de l'enseignant, l'interface est écrite en **Swing** (bibliothèque graphique incluse dans Java) : l'écran des fidèles est dessiné en Java2D, le panneau d'administration et ses 13 rubriques utilisent des composants Swing (thème sombre Nimbus). Dépendances : SQLite JDBC (base de données), JLayer (lecture de l'adhan en MP3) et JUnit 5 (tests). Le son utilise `javax.sound` (WAV) et JLayer (MP3).
>
> Après la conversion, un parcours automatique complet de l'application Swing (premier lancement, connexion, les 13 rubriques, mode prière, barre du haut, langues arabe / anglais / français, plein écran) a donné **42 vérifications sur 42 réussies**.
>
> **Horaires automatiques et adhan.** Les horaires sont maintenant calculés par l'application (calcul astronomique, sans Internet) pour la ville de la mosquée : rien à saisir. Méthode par défaut : Maroc (Fajr 19°, Icha 17°), avec d'autres méthodes au choix. Les jours saisis ou corrigés à la main ne sont jamais remplacés. L'adhan (MP3 ou WAV) est joué à l'heure de chaque prière ; une barre sur l'écran permet de l'arrêter (■) et de régler le volume (− / +) ; Échap ou Espace l'arrête aussi. Parcours automatique : **59 vérifications sur 59 réussies**, puis **68 sur 68** après les derniers ajouts : écran d'attente de l'iqama, une seule langue à l'écran, ville choisie dans une liste, bouton ✕ (placé à gauche en arabe), œil pour afficher le mot de passe, mot de passe oublié avec question secrète, puis **115 sur 115** avec les horaires de demain calculés tout de suite s'ils manquent après l'Icha, « Commencer la prière » qui coupe l'adhan (plus aucune voix), l'adhan qui continue pendant les modifications du panneau (enregistrer, calculer, plein écran, changement de langue ; Échap ne le coupe pas quand le panneau est ouvert), le message d'erreur de connexion centré dans l'arc, le cas d'une ancienne base sans question secrète (explication entière sans formulaire inutile ; la question se définit à la création de l'admin ou dans Paramètres), l'ajout d'une ville (nom, nom arabe, latitude, longitude ; nom vide, coordonnées hors limites et doublon refusés ; horaires calculés pour la ville ajoutée ; villes fournies non supprimables) et les horaires pris sur Internet (API Aladhan) quand la connexion marche — sans connexion, les horaires calculés sont gardés ; avec la connexion, les jours calculés passent en « Internet » et le jour corrigé à la main est gardé — et avec les dernières corrections : bouton « Commencer la prière » sur l'écran d'attente de l'iqama (l'écran passe tout de suite à « Prière en cours »), annonces, invocations et adhkar dans une seule langue, invocation après l'adhan sur l'écran d'attente de l'iqama, champ mot de passe aligné (œil dans le champ), changement de ville de la mosquée qui recalcule les horaires, une seule question secrète, puis **122 sur 122** avec la localisation automatique (position détectée par Internet : sans connexion, message « position introuvable » et rien n'est changé ; avec une position proche d'Ifrane, la ville de calcul, la ville de la mosquée et les horaires de demain passent à Ifrane ; un choix manuel de ville désactive la détection) (horaires calculés dès le premier lancement, changement de ville, jour corrigé gardé, adhan MP3 joué à l'heure, volume, arrêt par bouton et par Échap). Les vérifications ci-dessous avaient été faites avec la version précédente et ont été refaites sur la version Swing pour les parcours principaux.

L'application complète a été lancée sur un écran virtuel, puis parcourue écran par écran comme le ferait un utilisateur (base de données vierge au départ). **Résultat : 69 vérifications sur 69 réussies.**

| Parcours | Vérifications réussies |
|---|---|
| Premier lancement | Assistant affiché (EF-A06) ; mot de passe de moins de 8 caractères refusé ; compte créé |
| Connexion | Mauvais mot de passe refusé avec message générique (EF-A03) ; bon mot de passe accepté |
| Horaires | Ordre invalide refusé (RG-02) ; format `25:70` refusé ; ajout du jour (EF-A08) et du lendemain (EF-A12) ; même date = modification (RG-01, EF-A10) |
| Mosquée | Nom saisi dans l'assistant bien enregistré ; modification enregistrée |
| Messages | 5 messages par défaut ; hadith sans source refusé (R-10) ; annonce ajoutée (EF-A27) |
| Personnalisation et paramètres | Enregistrement des réglages ; ancien mot de passe faux refusé ; changement de mot de passe (EF-A05) |
| Display | Retour au Display après déconnexion ; plein écran (EF-D27) ; nom de la mosquée (EF-D22) ; prochaine prière (EF-D14) ; date en arabe (grégorienne et hégirienne) ; ville des horaires affichée en français et en arabe |
| Navigation | L'administration s'ouvre dans un panneau latéral par-dessus l'écran des fidèles ; `Ctrl+Alt+A` ou ☰ ouvre la connexion (EF-D28) puis referme le panneau ; fermer le panneau verrouille l'administration (RG-05) ; une modification (ex. la ville) apparaît immédiatement sur l'écran derrière le panneau (EF-T04) ; 2e lancement : Display direct (EF-T01) |
| Cas particuliers | Mode « prière en cours » avec invocation et sa source ; absence des horaires du lendemain signalée (EF-D18) ; invocations supprimées qui ne réapparaissent pas au lancement suivant ; image de fond introuvable sans plantage et journal d'erreurs créé (EF-T02) |

Le Display a aussi été affiché en 1366×768 et en 1920×1080 (ENF-21) : aucun texte coupé, y compris les textes longs en arabe.

### Fonctions ajoutées sur le modèle de Tawkit (vérifiées)

| Fonction | Vérification |
|---|---|
| Chourouk (lever du soleil) : saisie facultative, ordre Fajr < Chourouk < Dohr, 6e carte | Chourouk avant le Fajr refusé ; Chourouk enregistré et affiché |
| Iqama : minutes par prière affichées sur les cartes (ex. 10’), compte à rebours « الإقامة بعد » après l'adhan | Minutes visibles sur les cartes ; écran d'attente de l'iqama |
| Corrections : heure d'été, ± minutes par prière, Icha +30 min en Ramadan, heure de la Joumou'a | Tests unitaires `HorairesEffectifsTest` ; heure de Joumou'a invalide refusée |
| Écran pendant la prière : invocation, écran noir (avec ou sans l'heure) ou aucun changement ; durée par prière | Les trois modes enregistrés et affichés |
| Adhkar après la prière (type « Dhikr », avec source obligatoire), durée réglable | Adhkar affichés au centre après la prière |
| Bandeau des messages défilant (option) | Le texte se déplace de droite à gauche |
| Alerte sonore à l'heure de l'adhan (fichier WAV copié dans l'application, joué avec `javax.sound`) | Alerte sans fichier refusée |
| Sauvegarde / restauration de toutes les données dans un fichier | Tests unitaires `SauvegardeControllerTest` |
| Thèmes : vert émeraude, rouge, bleu nuit, noir, clair | Affichage vérifié en vert et en rouge |
| Plein écran (rubrique et touche F11), raccourcis, à propos (« TAWKIT DESKTOP 1.0 », programme gratuit) | Pages affichées |
| Barre du haut (souris tout en haut de l'écran) : Réduire, Plein écran, Quitter avec confirmation | Barre affichée ; « Quitter » demande confirmation ; « Annuler » laisse l'application ouverte |
| Langue de l'application : العربية, Français, English (rubrique « Langue » et premier écran) | En arabe : écran des fidèles, panneau (de droite à gauche), pages, connexion et assistant entièrement en arabe ; en anglais : tout en anglais ; choix enregistré dans la base et repris au lancement suivant ; retour au français |
