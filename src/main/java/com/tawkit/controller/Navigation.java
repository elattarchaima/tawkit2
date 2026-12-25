package com.tawkit.controller;

import com.tawkit.service.AuthService;
import com.tawkit.util.I18n;
import com.tawkit.view.BarreFenetre;
import com.tawkit.view.DisplayFrame;
import com.tawkit.view.Theme;
import java.awt.AWTEvent;
import java.awt.Color;
import java.awt.ComponentOrientation;
import java.awt.Dimension;
import java.awt.GraphicsConfiguration;
import java.awt.KeyboardFocusManager;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.Toolkit;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLayeredPane;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.WindowConstants;

/**
 * Navigation décide de ce qui est affiché dans la fenêtre : assistant de premier lancement,
 * écran des fidèles, connexion ou administration.
 * Tout est « static » : l'application n'a qu'une seule fenêtre et une seule navigation,
 * et n'importe quelle page peut appeler Navigation.fermerPanneau(), Navigation.auth()…
 */
public final class Navigation {

    // ---------- Constantes ----------
    private static final int LARGEUR_CONNEXION = 460;   // largeur du panneau d'administration, en pixels
    private static final int TOUT_L_ECRAN = -1;         // valeur spéciale : le panneau couvre tout l'écran (connexion « mihrab »)
    private static final int LARGEUR_ADMIN_MIN = 860;   // largeur minimale du panneau quand une page a des tableaux
    private static final int LARGEUR_ADMIN_MAX = 1000;  // largeur maximale du panneau

    // ---------- Variables (état de la navigation) ----------
    private static JFrame fenetre;                      // la fenêtre principale (créée dans App.java)
    private static AuthService authService;             // service de connexion (sait si l'admin est connecté)
    private static DisplayController displayController; // contrôleur de l'écran des fidèles (calcule ce qu'il faut afficher)
    private static DisplayFrame ecran;                  // la vue de l'écran des fidèles, ou null
    private static JLayeredPane calques;                // les couches : écran + panneau + bouton ✕
    private static JComponent panneau;                  // le panneau ouvert (connexion ou admin), ou null s'il est fermé
    private static int largeurPanneau = LARGEUR_CONNEXION;            // largeur actuelle du panneau
    private static BarreFenetre barreFenetre;           // le bouton ✕ en haut
    private static boolean pleinEcran = false;          // vrai si on est en plein écran
    private static boolean raccourcisInstalles = false; // vrai quand les raccourcis clavier sont déjà installés
    private static Rectangle tailleFenetre = new Rectangle(0, 0, 1100, 680);   // taille de la fenêtre normale, pour y revenir

    // Constructeur privé : on n'écrit jamais « new Navigation() », on utilise directement Navigation.xxx()
    private Navigation() { }

    /** Appelée une seule fois par App.java au démarrage. */
    public static void init(JFrame frame, AuthService auth) {
        fenetre = frame;                 // on garde la fenêtre pour la modifier plus tard
        authService = auth;              // on garde le service de connexion (DatabaseAuthService, qui lit la table admin)
        panneau = null;                  // au départ, aucun panneau n'est ouvert

        // setDefaultCloseOperation : que faire quand on ferme la fenêtre ?
        // DO_NOTHING_ON_CLOSE = ne rien faire tout seul. Pourquoi ? Le plein écran appelle dispose()
        // sur la fenêtre (voir mettrePleinEcran) et on ne veut pas que l'application s'arrête à ce moment-là.
        fenetre.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);

        // addWindowListener : on écoute les événements de la fenêtre.
        fenetre.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {   // appelée quand l'utilisateur ferme vraiment (Alt+F4, ✕ de Windows)
                quitterApplication();                     // arrête l'écran puis ferme le programme
            }
        });

        installerRaccourcis();           // installe Ctrl+Alt+A, F11, Échap et la souris en haut (voir plus bas)
    }

    // Donne le service de connexion aux autres classes (ex. LoginController appelle Navigation.auth().login(...))
    public static AuthService auth() {
        return authService;
    }

    // Donne la fenêtre aux autres classes (ex. pour afficher une boîte de dialogue)
    public static JFrame fenetre() {
        return fenetre;
    }

    /** Premier écran : l'assistant s'il n'y a pas encore d'admin, sinon l'écran des fidèles. */
    public static void demarrer() {
        // hasAdmin() (dans DatabaseAuthService) fait un SELECT COUNT(*) sur la table admin
        if (authService.hasAdmin()) {
            afficherDisplay();           // un admin existe → écran des fidèles
        } else {
            afficherAssistant();         // aucun admin (premier lancement) → assistant de création du compte
        }
    }

    /** Crée l'écran des fidèles et les couches. */
    public static void afficherDisplay() {
        arreterDisplay();                // arrête l'ancien écran s'il existe (ses minuteries)

        ecran = new DisplayFrame();      // crée la vue : dessine l'heure, la date, les horaires…
        // setOnAdminAction : quand on clique sur ☰ dans l'écran, on appelle basculerPanneau()
        ecran.setOnAdminAction(Navigation::basculerPanneau);
        // crée le contrôleur et le relie à la vue (MVC : vue = DisplayFrame, contrôleur = DisplayController)
        displayController = new DisplayController(ecran);

        calques = new JLayeredPane();                                  // panneau à couches superposées
        calques.add(ecran, JLayeredPane.DEFAULT_LAYER);                // couche du bas : l'écran des fidèles
        // le bouton ✕ ; quand on clique dessus, il appelle quitterApplication()
        barreFenetre = new BarreFenetre(Navigation::quitterApplication);
        calques.add(barreFenetre, JLayeredPane.POPUP_LAYER);           // couche du haut : le bouton ✕

        // addComponentListener : quand la fenêtre change de taille, on replace les couches
        calques.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                placerCalques();         // recalcule la place de l'écran, du panneau et du ✕
            }
        });

        panneau = null;                                        // pas de panneau ouvert
        placerContenu(calques, I18n.t("nav.affichage"));       // met les couches dans la fenêtre + titre « Affichage »
        displayController.start();                             // lance la minuterie : l'écran se met à jour chaque seconde
        mettrePleinEcran(true);                                // passe en plein écran 
        placerCalques();                                       // place les couches à la bonne taille
    }

    /** Ouvre ou ferme le panneau (Ctrl+Alt+A et bouton ☰). */
    public static void basculerPanneau() {
        if (panneau != null) {           // un panneau est déjà ouvert ?
            fermerPanneau();             // → on le ferme (et l'admin est déconnecté)
        } else {
            ouvrirAccesAdmin();          // → sinon on ouvre l'accès à l'administration
        }
    }

    /** Ouvre l'administration si l'admin est connecté, sinon l'écran de connexion. */
    public static void ouvrirAccesAdmin() {
        // isLoggedIn() (dans DatabaseAuthService) : vrai si un admin s'est connecté (adminConnecte != null)
        if (authService != null && authService.isLoggedIn()) {
            afficherAdministration();    // déjà connecté → liste des rubriques
        } else {
            afficherConnexion();         // pas connecté → écran du mot de passe
        }
    }

    /** Assistant de premier lancement. */
    public static void afficherAssistant() {
        arreterDisplay();                                          // pas d'écran des fidèles pendant l'assistant
        mettrePleinEcran(false);                                   // fenêtre normale (avec la barre de Windows)
        SetupController assistant = new SetupController();         // la page : mosquée, ville, admin, question secrète
        placerContenu(assistant, I18n.t("nav.configuration"));     // met la page dans la fenêtre + titre
        fenetre.setVisible(true);                                  // affiche la fenêtre
    }

    /** Écran de connexion (mot de passe). */
    public static void afficherConnexion() {
        if (calques == null) {           // l'écran des fidèles n'existe pas encore ?
            afficherDisplay();           // → on le crée d'abord (la connexion s'affiche par-dessus)
        }
        // LoginController = la page du mot de passe ; TOUT_L_ECRAN = elle couvre tout l'écran (mihrab)
        ouvrirPanneau(new LoginController(), TOUT_L_ECRAN);
    }

    /** Panneau d'administration, réservé à l'administrateur connecté. */
    public static void afficherAdministration() {
        // Sécurité : on vérifie encore la connexion. Même si une autre classe appelle cette méthode,
        // on ne peut pas ouvrir l'administration sans mot de passe.
        if (authService == null || !authService.isLoggedIn()) {
            afficherConnexion();         // pas connecté → écran du mot de passe
            return;                      // et on s'arrête ici
        }
        if (calques == null) {
            afficherDisplay();           // l'écran des fidèles doit exister derrière le panneau
        }
        // AdminController = la liste des 13 rubriques ; panneau de 460 px de large
        ouvrirPanneau(new AdminController(), LARGEUR_CONNEXION);
    }

    /** Ferme le panneau : l'administration est verrouillée (déconnexion). */
    public static void fermerPanneau() {
        if (authService != null) {
            authService.logout();        // logout() : adminConnecte = null → mot de passe redemandé la prochaine fois
        }
        if (calques != null && panneau != null) {
            calques.remove(panneau);     // retire le panneau des couches
            calques.repaint();           // redessine l'écran sans le panneau
        }
        panneau = null;                  // plus aucun panneau ouvert
        if (ecran != null) {
            ecran.requestFocusInWindow();   // le clavier revient à l'écran (pour que F11, Échap… marchent)
        }
        rafraichirDisplay();             // met à jour l'écran des fidèles avec les derniers réglages
    }

    // Met à jour l'écran des fidèles (appelée après chaque « Enregistrer » dans l'administration)
    public static void rafraichirDisplay() {
        if (displayController != null) {
            displayController.refresh();   // relit la base (horaires, messages, réglages) et redessine
        }
    }

    // Panneau étroit pour la liste des rubriques, large pour une page avec tableaux
    public static void ajusterLargeurPanneau(boolean large) {
        if (panneau == null || calques == null || largeurPanneau == TOUT_L_ECRAN) {
            return;                                    // rien à faire : pas de panneau, ou c'est la connexion plein écran
        }
        int largeurEcran = calques.getWidth() <= 0 ? 1366 : calques.getWidth();   // getWidth() : largeur actuelle
        int largeur = LARGEUR_CONNEXION;               // par défaut : 460 px
        if (large) {
            // 60 % de l'écran, mais entre 860 et 1000 px
            largeur = (int) Math.min(LARGEUR_ADMIN_MAX, Math.max(LARGEUR_ADMIN_MIN, largeurEcran * 0.6));
            // et on laisse au moins 120 px de l'écran des fidèles visibles
            largeur = Math.min(largeur, Math.max(LARGEUR_CONNEXION, largeurEcran - 120));
        }
        largeurPanneau = largeur;
        placerCalques();                               // applique la nouvelle largeur
    }

    /** Change la langue de toute l'application. */
    public static void changerLangue(String code) {
        I18n.setLangue(code);                          // charge messages_ar / messages / messages_en.properties
        boolean plein = estPleinEcran();               // on retient si on était en plein écran
        // detacherAdhan() : récupère l'adhan en cours SANS l'arrêter
        com.tawkit.util.Son adhan = displayController != null ? displayController.detacherAdhan() : null;
        com.tawkit.model.PrayerType type = displayController != null ? displayController.typeAdhan() : null;
        afficherDisplay();                             // reconstruit l'écran dans la nouvelle langue
        if (adhan != null && displayController != null) {
            displayController.reprendreAdhan(adhan, type);   // le nouvel écran reprend l'adhan (il continue)
        }
        mettrePleinEcran(plein);                       // remet le même mode (plein écran ou non)
        afficherAdministration();                      // rouvre l'administration (l'admin reste connecté)
    }

    // Joue l'adhan tout de suite (bouton « Tester sur l'écran » de la page Son de l'adhan)
    public static void testerAdhan() {
        if (displayController != null) {
            displayController.refresh();               // relit les réglages (fichier, volume)
            displayController.jouerAdhanMaintenant();  // lance l'adhan et affiche la barre ■ − +
        }
    }

    // Vrai si un adhan est en train d'être joué
    public static boolean adhanEnCours() {
        return displayController != null && displayController.adhanEnCours();
    }

    /** Ferme l'application (bouton ✕, Alt+F4). */
    public static void quitterApplication() {
        arreter();                       // arrête l'écran (minuteries, adhan)
        if (fenetre != null) {
            fenetre.dispose();           // détruit la fenêtre
        }
        System.exit(0);                  // arrête le programme Java (0 = fin normale)
    }

    /** Passe en plein écran ou en sort (F11 ou rubrique « Plein écran »). */
    public static void basculerPleinEcran() {
        mettrePleinEcran(!pleinEcran);   // !pleinEcran = l'inverse : plein écran → normal, normal → plein écran
    }

    // Vrai si on est en plein écran (utilisé par la rubrique « Plein écran » pour afficher ON/OFF)
    public static boolean estPleinEcran() {
        return pleinEcran;
    }

    // Vrai si un panneau (connexion ou admin) est ouvert
    public static boolean panneauOuvert() {
        return panneau != null;
    }

    // Arrête les minuteries de l'écran (avant de fermer l'application)
    public static void arreter() {
        arreterDisplay();
    }

    // ---------- outils (privés : utilisés seulement dans ce fichier) ----------

    /** Ouvre un panneau (connexion ou administration) au-dessus de l'écran. */
    private static void ouvrirPanneau(JComponent contenu, int largeur) {
        if (panneau != null) {
            calques.remove(panneau);     // retire l'ancien panneau s'il y en avait un
        }
        // nouveau = il faut faire l'animation (le panneau n'était pas déjà ouvert)
        boolean nouveau = panneau == null || largeurPanneau == TOUT_L_ECRAN;
        JPanel cadre = new JPanel(new java.awt.BorderLayout());   // un cadre qui contiendra la page
        if (largeur == TOUT_L_ECRAN) {
            nouveau = false;             // la connexion (mihrab) apparaît sur place, sans glisser
            cadre.setOpaque(false);      // cadre transparent : on voit l'écran derrière l'arc
        } else {
            cadre.setBackground(Theme.ADMIN_FOND);   // fond sombre de l'administration
            // petite bordure noire du côté de l'écran (à droite en français, à gauche en arabe)
            cadre.setBorder(BorderFactory.createMatteBorder(0, I18n.droiteAGauche() ? 1 : 0, 0,
                    I18n.droiteAGauche() ? 0 : 1, new Color(0, 0, 0, 160)));
        }
        cadre.add(contenu);              // met la page (LoginController ou AdminController) dans le cadre
        // applyComponentOrientation : en arabe, tout s'écrit et s'aligne de droite à gauche
        cadre.applyComponentOrientation(I18n.droiteAGauche()
                ? ComponentOrientation.RIGHT_TO_LEFT : ComponentOrientation.LEFT_TO_RIGHT);
        panneau = cadre;                 // c'est maintenant le panneau ouvert
        largeurPanneau = largeur;
        calques.add(panneau, JLayeredPane.PALETTE_LAYER);   // couche du milieu : au-dessus de l'écran, sous le ✕
        placerCalques();                 // place le panneau à la bonne taille
        calques.revalidate();            // recalcule la mise en page
        calques.repaint();               // redessine
        if (nouveau) {
            glisser(panneau);            // animation : le panneau glisse depuis le bord
        }
        // invokeLater : exécute ce code juste après, quand la page est affichée
        SwingUtilities.invokeLater(() -> {
            if (contenu instanceof LoginController login) {
                login.focusIdentifiant();   // le curseur se met dans le champ « Identifiant »
            }
        });
    }

    /** Animation : le panneau glisse depuis le bord de l'écran en 220 ms. */
    private static void glisser(JComponent p) {
        final long debut = System.currentTimeMillis();   // heure de départ en millisecondes
        Timer t = new Timer(15, null);                   // minuterie qui se déclenche toutes les 15 ms
        t.addActionListener(e -> {                       // code exécuté toutes les 15 ms
            // avance = 0 au début, 1 à la fin (après 220 ms)
            double avance = Math.min(1, (System.currentTimeMillis() - debut) / 220.0);
            if (p != panneau) {          // le panneau a été fermé ou remplacé pendant l'animation ?
                t.stop();                // → on arrête la minuterie
                return;
            }
            int decalage = (int) Math.round((1 - avance) * largeurPanneau);   // distance qu'il reste à parcourir
            Point pos = positionPanneau();                                    // position finale du panneau
            // setLocation : déplace le panneau (vient de droite en arabe, de gauche sinon)
            p.setLocation(pos.x + (I18n.droiteAGauche() ? decalage : -decalage), pos.y);
            if (avance >= 1) {
                t.stop();                // animation terminée
            }
        });
        t.start();                       // démarre la minuterie
    }

    // Position finale du panneau : à gauche (français) ou à droite (arabe), ou tout l'écran (connexion)
    private static Point positionPanneau() {
        int w = calques.getWidth();                      // largeur de la fenêtre
        if (largeurPanneau == TOUT_L_ECRAN) {
            return new Point(0, 0);                      // connexion : coin en haut à gauche, tout l'écran
        }
        int largeur = Math.min(largeurPanneau, Math.max(300, w));   // jamais plus large que la fenêtre
        return new Point(I18n.droiteAGauche() ? w - largeur : 0, 0);
    }

    /** Place chaque couche : écran, panneau, bouton ✕. */
    private static void placerCalques() {
        if (calques == null) {
            return;                                      // pas encore d'écran : rien à placer
        }
        int w = calques.getWidth();                      // largeur disponible
        int h = calques.getHeight();                     // hauteur disponible
        if (ecran != null) {
            ecran.setBounds(0, 0, w, h);                 // l'écran des fidèles prend toute la place
        }
        if (panneau != null) {
            Point pos = positionPanneau();               // où mettre le panneau
            int largeur = largeurPanneau == TOUT_L_ECRAN ? w : Math.min(largeurPanneau, Math.max(300, w));
            panneau.setBounds(pos.x, pos.y, largeur, h); // position et taille du panneau
            panneau.revalidate();                        // recalcule la mise en page du panneau
        }
        if (barreFenetre != null) {
            Dimension d = barreFenetre.getPreferredSize();   // taille souhaitée du bouton ✕
            // setBounds : ✕ en haut à droite ; en arabe en haut à gauche (le menu ☰ est alors à droite)
            barreFenetre.setBounds(I18n.droiteAGauche() ? 0 : w - d.width, 0, d.width, d.height);
        }
    }

    // Arrête l'écran actuel avant d'en créer un nouveau (ou avant de quitter)
    private static void arreterDisplay() {
        if (displayController != null) {
            displayController.stop();    // arrête les minuteries et l'adhan
            displayController = null;
        }
        ecran = null;                    // on oublie l'ancien écran et ses couches
        calques = null;
        panneau = null;
        barreFenetre = null;
    }

    // Met une page dans la fenêtre et change le titre de la fenêtre
    private static void placerContenu(JComponent contenu, String titre) {
        fenetre.setContentPane(contenu);                 // remplace tout le contenu de la fenêtre
        fenetre.setTitle("Tawkit Desktop — " + titre);   // titre affiché dans la barre de Windows
        fenetre.revalidate();                            // recalcule la mise en page
        fenetre.repaint();                               // redessine
    }

    /** Plein écran (plein = true) ou fenêtre normale (plein = false). */
    private static void mettrePleinEcran(boolean plein) {
        if (fenetre == null) {
            return;                                      // pas encore de fenêtre : rien à faire
        }
        // isDisplayable() : vrai si la fenêtre existe à l'écran
        if (plein == pleinEcran && fenetre.isDisplayable()) {
            fenetre.setVisible(true);                    // déjà dans le bon mode : on l'affiche simplement
            return;
        }
        // getGraphicsConfiguration() : l'écran physique où se trouve la fenêtre (utile avec 2 écrans)
        GraphicsConfiguration ecranPhysique = fenetre.getGraphicsConfiguration();
        // On passe en plein écran depuis une fenêtre normale (avec la barre de Windows) :
        // getBounds() donne sa position et sa taille ; on les garde pour y revenir plus tard
        if (plein && fenetre.isDisplayable() && !fenetre.isUndecorated()) {
            tailleFenetre = fenetre.getBounds();
        }
        pleinEcran = plein;                              // on retient le nouveau mode
        boolean visible = fenetre.isVisible();           // la fenêtre était-elle affichée ?
        // dispose() : cache la fenêtre. Obligatoire : Java refuse setUndecorated() sur une fenêtre affichée
        fenetre.dispose();
        // setUndecorated(true) : sans barre de titre de Windows ; (false) : avec la barre
        fenetre.setUndecorated(plein);
        if (plein) {
            // Taille de l'écran : celle de l'écran physique, sinon Toolkit.getScreenSize()
            // (« condition ? a : b » = si condition alors a, sinon b)
            Rectangle zone = ecranPhysique == null
                    ? new Rectangle(Toolkit.getDefaultToolkit().getScreenSize())
                    : ecranPhysique.getBounds();
            fenetre.setBounds(zone);                     // la fenêtre couvre tout l'écran
        } else {
            fenetre.setBounds(tailleFenetre);            // retour à l'ancienne taille
            if (tailleFenetre.x == 0 && tailleFenetre.y == 0) {
                fenetre.setLocationRelativeTo(null);     // pas de position connue : au centre de l'écran
            }
        }
        if (visible || plein) {
            fenetre.setVisible(true);                    // réaffiche la fenêtre
        }
        if (ecran != null) {
            ecran.requestFocusInWindow();                // le clavier revient à l'écran (F11, Ctrl+Alt+A)
        }
        placerCalques();                                 // replace les couches à la nouvelle taille
    }

    /** Raccourcis clavier (Ctrl+Alt+A, F11, Échap) et souris en haut de l'écran (bouton ✕). */
    private static void installerRaccourcis() {
        if (raccourcisInstalles) {
            return;                      // déjà installés : on ne les ajoute pas deux fois
        }
        raccourcisInstalles = true;

        // KeyboardFocusManager.addKeyEventDispatcher : reçoit CHAQUE touche de l'application,
        // avant les champs et les boutons. « e » = la touche appuyée (KeyEvent).
        // On renvoie true = « touche utilisée, ne la donne à personne d'autre » ; false = laisse passer.
        KeyboardFocusManager.getCurrentKeyboardFocusManager().addKeyEventDispatcher(e -> {
            // getID() : type d'événement ; on ne traite que l'appui (KEY_PRESSED)
            if (e.getID() != KeyEvent.KEY_PRESSED || fenetre == null) {
                return false;
            }
            // Pendant l'adhan, panneau fermé : Échap, ou Espace (sauf dans un champ de texte), arrête l'adhan.
            // Panneau ouvert : ces touches servent à écrire, l'adhan continue (on l'arrête avec le bouton ■).
            if (displayController != null && displayController.adhanEnCours() && panneau == null
                    && (e.getKeyCode() == KeyEvent.VK_ESCAPE || (e.getKeyCode() == KeyEvent.VK_SPACE
                    && !(e.getComponent() instanceof javax.swing.text.JTextComponent)))) {
                displayController.arreterAdhan();    // arrête le son et cache la barre de l'adhan
                return true;
            }
            // getKeyCode() == VK_A (touche A), isControlDown() (Ctrl), isAltDown() (Alt)
            if (calques != null && e.getKeyCode() == KeyEvent.VK_A && e.isControlDown() && e.isAltDown()) {
                basculerPanneau();                   // ouvre ou ferme le panneau
                return true;
            }
            // touche F11
            if (e.getKeyCode() == KeyEvent.VK_F11) {
                basculerPleinEcran();                // plein écran ↔ fenêtre normale
                return true;
            }
            // Échap en plein écran → on quitte le plein écran
            if (e.getKeyCode() == KeyEvent.VK_ESCAPE && pleinEcran && calques != null) {
                mettrePleinEcran(false);             // fenêtre normale
                return true;
            }
            return false;                            // autre touche : on la laisse aux champs et boutons
        });

        // Toolkit.addAWTEventListener reçoit tous les mouvements de souris de l'application
        Toolkit.getDefaultToolkit().addAWTEventListener(evenement -> {
            // MOUSE_MOVED = la souris bouge ; on vérifie qu'elle est au-dessus de nos couches
            // isDescendingFrom : le composant sous la souris est-il à l'intérieur de « calques » ?
            if (evenement.getID() == MouseEvent.MOUSE_MOVED && barreFenetre != null && calques != null
                    && evenement instanceof MouseEvent souris && souris.getComponent() != null
                    && SwingUtilities.isDescendingFrom(souris.getComponent(), calques)) {
                // convertPoint : position de la souris dans le repère de « calques »
                Point p = SwingUtilities.convertPoint(souris.getComponent(), souris.getPoint(), calques);
                // Souris tout en haut (6 premiers pixels) et ✕ caché → on montre le ✕
                if (p.y <= 6 && !barreFenetre.isVisible()) {
                    barreFenetre.montrer();          // affiche le ✕ (il se cache tout seul après 1,2 s)
                    placerCalques();                 // le place en haut à droite (à gauche en arabe)
                }
            }
        }, AWTEvent.MOUSE_MOTION_EVENT_MASK);        // on ne veut que les mouvements de souris
    }
}
