package com.tawkit.dao;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Gère la connexion à la base SQLite (fichier tawkit.db).
 * Au premier appel, crée les 6 tables et les données par défaut si besoin.
 */
public class DatabaseConnection {

    // Le fichier tawkit.db est créé à la racine du projet
    private static final String URL = "jdbc:sqlite:tawkit.db";

    // Pour n'initialiser la base qu'une seule fois par exécution
    private static boolean initialise = false;

    /** Chemin complet du fichier de la base (utilisé par la sauvegarde / restauration). */
    public static java.nio.file.Path cheminBase() {
        return java.nio.file.Path.of("tawkit.db").toAbsolutePath();
    }

    /** Après une restauration : la base sera revérifiée (tables, colonnes) au prochain accès. */
    public static void reinitialiser() {
        initialise = false;
        com.tawkit.util.Villes.oublier();   // la base restaurée peut avoir d'autres villes ajoutées
    }

    /** Retourne une connexion prête à l'emploi (à fermer avec try-with-resources). */
    public static Connection getConnection() throws SQLException {
        if (!initialise) {
            initDatabase();
        }
        return ouvrirConnexion();
    }

    private static Connection ouvrirConnexion() throws SQLException {
        Connection conn = DriverManager.getConnection(URL);
        try (Statement st = conn.createStatement()) {
            st.execute("PRAGMA foreign_keys = ON");   // active les clés étrangères
            st.execute("PRAGMA busy_timeout = 5000"); // attend si les horaires Internet s'enregistrent en même temps
        }
        return conn;
    }

    /** Crée les tables et les données par défaut (sans rien écraser). */
    public static void initDatabase() {
        try (Connection conn = ouvrirConnexion();
             Statement st = conn.createStatement()) {

            creerTables(st);
            insererDonneesParDefaut(st);
            initialise = true;
            System.out.println("[BD] Base de données prête (tawkit.db).");

        } catch (SQLException e) {
            System.err.println("[BD] Erreur d'initialisation : " + e.getMessage());
        }
    }

    private static void creerTables(Statement st) throws SQLException {

        st.execute("""
            CREATE TABLE IF NOT EXISTS mosque (
                id        INTEGER PRIMARY KEY AUTOINCREMENT,
                name      TEXT NOT NULL,
                city      TEXT,
                address   TEXT,
                country   TEXT,
                latitude  REAL,
                longitude REAL,
                timezone  TEXT
            )
            """);

        // RG-01 : un seul jeu d'horaires par date et par mosquée (UNIQUE)
        st.execute("""
            CREATE TABLE IF NOT EXISTS prayer_schedule (
                id        INTEGER PRIMARY KEY AUTOINCREMENT,
                mosque_id INTEGER NOT NULL DEFAULT 1,
                date      TEXT NOT NULL,
                fajr      TEXT NOT NULL,
                dohr      TEXT NOT NULL,
                asr       TEXT NOT NULL,
                maghrib   TEXT NOT NULL,
                icha      TEXT NOT NULL,
                source    TEXT NOT NULL DEFAULT 'MANUAL',
                UNIQUE (mosque_id, date),
                FOREIGN KEY (mosque_id) REFERENCES mosque(id) ON DELETE CASCADE
            )
            """);

        st.execute("""
            CREATE TABLE IF NOT EXISTS admin (
                id            INTEGER PRIMARY KEY AUTOINCREMENT,
                username      TEXT NOT NULL UNIQUE,
                password_hash TEXT NOT NULL,
                salt          TEXT NOT NULL
            )
            """);

        st.execute("""
            CREATE TABLE IF NOT EXISTS message (
                id     INTEGER PRIMARY KEY AUTOINCREMENT,
                type   TEXT NOT NULL,
                text   TEXT NOT NULL,
                source TEXT,
                active INTEGER NOT NULL DEFAULT 1
            )
            """);

        st.execute("""
            CREATE TABLE IF NOT EXISTS display_settings (
                id                  INTEGER PRIMARY KEY,
                theme               TEXT,
                background_color    TEXT,
                text_color          TEXT,
                highlight_color     TEXT,
                background_image    TEXT,
                font_size           TEXT,
                show_hijri_date     INTEGER,
                show_messages       INTEGER,
                show_mosque_name    INTEGER,
                show_gregorian_date INTEGER NOT NULL DEFAULT 1,
                show_weekday        INTEGER NOT NULL DEFAULT 1,
                show_countdown      INTEGER NOT NULL DEFAULT 1,
                message_duration    INTEGER
            )
            """);
        assurerColonnesDisplaySettings(st);

        // Réglages « façon Tawkit » (iqama, corrections, écran pendant la prière, adhkar, son…)
        // rangés sous forme clé / valeur : on peut en ajouter sans modifier le schéma.
        // Villes ajoutées par l'administrateur (en plus des 49 villes du Maroc fournies)
        st.execute("""
            CREATE TABLE IF NOT EXISTS ville (
                id        INTEGER PRIMARY KEY AUTOINCREMENT,
                nom       TEXT NOT NULL UNIQUE,
                nom_ar    TEXT,
                latitude  REAL NOT NULL CHECK (latitude BETWEEN -90 AND 90),
                longitude REAL NOT NULL CHECK (longitude BETWEEN -180 AND 180)
            )
            """);

        st.execute("""
            CREATE TABLE IF NOT EXISTS app_option (
                cle    TEXT PRIMARY KEY,
                valeur TEXT NOT NULL
            )
            """);

        // Lever du soleil (Chourouk, EF-D13) : facultatif, ajouté aux bases existantes
        ajouterColonneSiAbsente(st, "prayer_schedule", "sunrise", "TEXT");

        st.execute("""
            CREATE TABLE IF NOT EXISTS app_settings (
                id          INTEGER PRIMARY KEY,
                time_format TEXT,
                language    TEXT,
                hijri_offset INTEGER
            )
            """);
    }

    private static void insererDonneesParDefaut(Statement st) throws SQLException {

        // Une mosquée par défaut (à modifier ensuite depuis l'administration)
        if (tableVide(st, "mosque")) {
            st.executeUpdate("INSERT INTO mosque (id, name, city, address, country, latitude, longitude, timezone) "
                    + "VALUES (1, 'Mosquée par défaut', 'Rabat', '', 'Maroc', 34.0209, -6.8416, 'Africa/Casablanca')");
        }

        // Réglages d'affichage par défaut
        if (tableVide(st, "display_settings")) {
            st.executeUpdate("INSERT INTO display_settings (id, theme, background_color, text_color, highlight_color, "
                    + "background_image, font_size, show_hijri_date, show_messages, show_mosque_name, "
                    + "show_gregorian_date, show_weekday, show_countdown, message_duration) "
                    + "VALUES (1, 'SOMBRE', '#0B3D2E', '#FFFFFF', '#F5C542', '', 'MOYEN', 1, 1, 1, 1, 1, 1, 15)");
        }

        // Paramètres généraux par défaut
        if (tableVide(st, "app_settings")) {
            st.executeUpdate("INSERT INTO app_settings (id, time_format, language, hijri_offset) "
                    + "VALUES (1, '24h', 'fr', 0)");
        }

        // Messages par défaut : annonce d'accueil et invocations (avec leur source, R-10).
        // Uniquement lors de la création de la base : un message supprimé par
        // l'administrateur ne doit jamais réapparaître au lancement suivant.
        if (tableVide(st, "message")) {
            st.executeUpdate("INSERT INTO message (type, text, source, active) "
                    + "VALUES ('ANNOUNCEMENT', 'Bienvenue à la mosquée', '', 1)");
            insererInvocationsParDefaut(st);
        }

        // Adhkar après la prière : insérés une seule fois (un adhkar supprimé ne revient pas)
        if (!optionPresente(st, "adhkar.initialises")) {
            insererAdhkarParDefaut(st);
            st.executeUpdate("INSERT OR REPLACE INTO app_option (cle, valeur) VALUES ('adhkar.initialises', 'true')");
        }

        // Pas d'administrateur par défaut : il est créé au premier lancement (EF-A06).
    }

    private static void insererInvocationsParDefaut(Statement st) throws SQLException {
        st.executeUpdate("INSERT INTO message (type, text, source, active) VALUES "
                + "('INVOCATION', 'اللهم افتح لي أبواب رحمتك — Ô Allah, ouvre-moi les portes de Ta miséricorde.', 'Sahih Muslim', 1),"
                + "('INVOCATION', 'اللهم رب هذه الدعوة التامة والصلاة القائمة، آت محمداً الوسيلة والفضيلة وابعثه مقاماً محموداً الذي وعدته — Ô Allah, Seigneur de cet appel parfait et de la prière que l''on va accomplir, accorde à Mouhammad l''intercession et l''excellence.', 'Sahih al-Bukhari', 1),"
                + "('INVOCATION', 'اللهم إني أسألك العفو والعافية في الدنيا والآخرة — Ô Allah, je Te demande le pardon et le bien-être ici-bas et dans l''au-delà.', 'Sunan Ibn Majah', 1),"
                + "('INVOCATION', 'سبحان الله وبحمده، سبحان الله العظيم — Gloire et louange à Allah, Gloire à Allah le Très Grand.', 'Sahih al-Bukhari & Muslim', 1)");
    }

    /** Adhkar authentiques et courts, avec leur source (R-10). Modifiables dans l'administration. */
    private static void insererAdhkarParDefaut(Statement st) throws SQLException {
        st.executeUpdate("INSERT INTO message (type, text, source, active) VALUES "
                + "('DHIKR', 'أستغفر الله، أستغفر الله، أستغفر الله — Je demande pardon à Allah (3 fois).', 'Sahih Muslim', 1),"
                + "('DHIKR', 'اللهم أنت السلام ومنك السلام، تباركت ذا الجلال والإكرام — Ô Allah, Tu es la Paix et de Toi vient la paix ; "
                + "béni sois-Tu, Ô Détenteur de la Majesté et de la Générosité.', 'Sahih Muslim', 1),"
                + "('DHIKR', 'سبحان الله (33)، الحمد لله (33)، الله أكبر (33)، لا إله إلا الله وحده لا شريك له، له الملك وله الحمد وهو على كل شيء قدير — "
                + "Gloire à Allah (33), louange à Allah (33), Allah est le plus Grand (33), puis : nulle divinité sauf Allah, Seul, sans associé ; "
                + "à Lui la royauté et la louange, et Il est capable de toute chose.', 'Sahih Muslim', 1),"
                + "('DHIKR', 'لا إله إلا الله وحده لا شريك له، له الملك وله الحمد وهو على كل شيء قدير، اللهم لا مانع لما أعطيت، ولا معطي لما منعت، "
                + "ولا ينفع ذا الجد منك الجد — Ô Allah, nul ne peut retenir ce que Tu donnes, ni donner ce que Tu retiens, "
                + "et la richesse du riche ne lui sert à rien auprès de Toi.', 'Sahih al-Bukhari & Muslim', 1)");
    }

    private static boolean optionPresente(Statement st, String cle) throws SQLException {
        try (ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM app_option WHERE cle = '" + cle + "'")) {
            return rs.next() && rs.getInt(1) > 0;
        }
    }

    /** Ajoute une colonne à une table existante si elle n'y est pas encore. */
    private static void ajouterColonneSiAbsente(Statement st, String table, String colonne, String type)
            throws SQLException {
        try (ResultSet rs = st.executeQuery("PRAGMA table_info(" + table + ")")) {
            while (rs.next()) {
                if (colonne.equals(rs.getString("name"))) {
                    return;
                }
            }
        }
        st.execute("ALTER TABLE " + table + " ADD COLUMN " + colonne + " " + type);
    }

    private static boolean tableVide(Statement st, String table) throws SQLException {
        try (ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM " + table)) {
            return rs.next() && rs.getInt(1) == 0;
        }
    }

    /** Ajoute les colonnes manquantes de display_settings sur une base existante. */
    private static void assurerColonnesDisplaySettings(Statement st) throws SQLException {
        boolean aGregorian = false;
        boolean aWeekday = false;
        boolean aCountdown = false;
        try (ResultSet rs = st.executeQuery("PRAGMA table_info(display_settings)")) {
            while (rs.next()) {
                String nom = rs.getString("name");
                if ("show_gregorian_date".equals(nom)) {
                    aGregorian = true;
                } else if ("show_weekday".equals(nom)) {
                    aWeekday = true;
                } else if ("show_countdown".equals(nom)) {
                    aCountdown = true;
                }
            }
        }
        if (!aGregorian) {
            st.execute("ALTER TABLE display_settings ADD COLUMN show_gregorian_date INTEGER NOT NULL DEFAULT 1");
        }
        if (!aWeekday) {
            st.execute("ALTER TABLE display_settings ADD COLUMN show_weekday INTEGER NOT NULL DEFAULT 1");
        }
        if (!aCountdown) {
            st.execute("ALTER TABLE display_settings ADD COLUMN show_countdown INTEGER NOT NULL DEFAULT 1");
        }
    }
}
