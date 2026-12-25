package com.tawkit;

import com.tawkit.controller.Navigation;
import com.tawkit.dao.AdminDAO;
import com.tawkit.dao.SettingsDAO;
import com.tawkit.service.DatabaseAuthService;
import com.tawkit.util.I18n;
import com.tawkit.util.JournalErreurs;
import com.tawkit.view.Theme;
import javax.swing.JFrame;
import javax.swing.SwingUtilities;

/** Point d'entrée de Tawkit Desktop (interface Swing). */
public class App {

    /** Point de départ : appelé par Java au lancement (mainClass dans pom.xml). */
    public static void main(String[] args) {
        JournalErreurs.installer();
        // Toute l'interface Swing est créée dans le fil d'affichage (Event Dispatch Thread)
        SwingUtilities.invokeLater(App::demarrer);
    }

    /** Langue choisie par l'administrateur (table app_settings), français si la base ne répond pas. */
    private static void chargerLangue() {
        try {
            // Langue choisie par l'administrateur (rubrique « Langue »), français par défaut
            I18n.setLangue(new SettingsDAO().loadAppSettings().getLanguage());
        } catch (RuntimeException e) {
            I18n.setLangue("fr");
        }
    }

    /** Crée la fenêtre et la confie à Navigation (exécuté dans le fil de Swing). */
    static void demarrer() {
        chargerLangue();
        // Les villes ajoutées par l'administrateur sont lues dans la base (table ville)
        com.tawkit.util.Villes.definirChargeur(() -> new com.tawkit.dao.VilleDAO().lister());
        Theme.installerThemeSombre();
        JFrame fenetre = new JFrame("Tawkit Desktop");
        fenetre.setMinimumSize(new java.awt.Dimension(900, 560));
        Navigation.init(fenetre, new DatabaseAuthService(new AdminDAO()));
        Navigation.demarrer();
    }
}
