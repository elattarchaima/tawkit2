package com.tawkit.service;

import com.tawkit.dao.AdminDAO;
import com.tawkit.exception.AuthenticationException;
import com.tawkit.exception.ValidationException;
import com.tawkit.util.I18n;
import com.tawkit.model.Admin;
import com.tawkit.util.PasswordHasher;

/**
 * Authentification avec la base SQLite (EF-A01 à EF-A06).
 * Utilise AdminDAO (Membre 3) et PasswordHasher.
 */
public class DatabaseAuthService implements AuthService {

    private final AdminDAO adminDAO;
    private Admin adminConnecte;   // null si personne n'est connecté

    /** Service de connexion qui lit et écrit la table admin (par AdminDAO). */
    public DatabaseAuthService(AdminDAO adminDAO) {
        this.adminDAO = adminDAO;
    }

    /** Vrai si un administrateur existe déjà (sinon : assistant de premier lancement). */
    @Override
    public boolean hasAdmin() {
        return adminDAO.exists();
    }

    /** Crée le premier administrateur : contrôles, puis sel aléatoire et hash PBKDF2. */
    @Override
    public void createFirstAdmin(String identifiant, char[] motDePasse) throws ValidationException {
        if (hasAdmin()) {
            throw new ValidationException(I18n.t("auth.existe"));
        }
        String id = identifiant == null ? "" : identifiant.trim();
        if (id.length() < 3 || id.length() > 30) {
            throw new ValidationException(I18n.t("auth.identifiant"));
        }
        if (motDePasse.length < 8) {
            throw new ValidationException(I18n.t("auth.mdpCourt"));
        }
        String sel = PasswordHasher.generateSalt();
        String hash = PasswordHasher.hash(motDePasse, sel);

        Admin admin = new Admin(id, hash, sel);
        adminDAO.create(admin);

        // AdminDAO.create remplit l'id en cas de succès ; s'il vaut encore 0, l'enregistrement a échoué.
        if (admin.getId() == 0) {
            throw new ValidationException(I18n.t("auth.echec"));
        }
    }

    /** Connexion : cherche l'admin et compare le hash du mot de passe saisi avec celui enregistré. */
    @Override
    public void login(String identifiant, char[] motDePasse) throws AuthenticationException {
        Admin admin = adminDAO.findByUsername(identifiant == null ? "" : identifiant.trim());   // SELECT dans admin
        // Bon mot de passe = même hash avec le sel enregistré
        boolean valide = admin != null
                && PasswordHasher.verify(motDePasse, admin.getSalt(), admin.getPasswordHash());
        if (!valide) {
            // Message générique : on ne dit pas si c'est l'identifiant ou le mot de passe (EF-A03)
            throw new AuthenticationException(I18n.t("auth.incorrect"));
        }
        adminConnecte = admin;                            // isLoggedIn() devient vrai
    }

    /** Changement du mot de passe : l'ancien doit être bon, le nouveau a son propre sel. */
    @Override
    public void changePassword(char[] ancien, char[] nouveau)
            throws AuthenticationException, ValidationException {
        if (adminConnecte == null) {
            throw new AuthenticationException(I18n.t("auth.connecte"));
        }
        if (!PasswordHasher.verify(ancien, adminConnecte.getSalt(), adminConnecte.getPasswordHash())) {
            throw new AuthenticationException(I18n.t("auth.actuel"));
        }
        if (nouveau.length < 8) {
            throw new ValidationException(I18n.t("auth.nouveauCourt"));
        }
        String sel = PasswordHasher.generateSalt();
        adminConnecte.changePassword(PasswordHasher.hash(nouveau, sel), sel);
        adminDAO.updatePassword(adminConnecte);
    }

    /** Déconnexion : plus aucun admin connecté. */
    @Override
    public void logout() {
        adminConnecte = null;
    }

    /** Vrai si un admin est connecté. */
    @Override
    public boolean isLoggedIn() {
        return adminConnecte != null;
    }
}