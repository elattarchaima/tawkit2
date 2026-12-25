package com.tawkit.service;

import com.tawkit.exception.AuthenticationException;
import com.tawkit.exception.ValidationException;
import com.tawkit.util.PasswordHasher;

/**
 * Version provisoire de AuthService : le compte est gardé en mémoire.
 * Sera remplacée par une version qui utilise AdminDAO (base SQLite).
 */
public class InMemoryAuthService implements AuthService {

    private String username;
    private String salt;
    private String hash;
    private boolean connecte;

    /** Vrai si un administrateur existe déjà. */
    @Override
    public boolean hasAdmin() {
        return username != null;
    }

    /** Crée l'administrateur en mémoire (utilisé dans les tests, sans base). */
    @Override
    public void createFirstAdmin(String identifiant, char[] motDePasse) throws ValidationException {
        if (hasAdmin()) {
            throw new ValidationException("Un administrateur existe déjà.");
        }
        String id = identifiant == null ? "" : identifiant.trim();
        if (id.length() < 3 || id.length() > 30) {
            throw new ValidationException("L'identifiant doit contenir entre 3 et 30 caractères.");
        }
        if (motDePasse.length < 8) {
            throw new ValidationException("Le mot de passe doit contenir au moins 8 caractères.");
        }
        username = id;
        salt = PasswordHasher.generateSalt();
        hash = PasswordHasher.hash(motDePasse, salt);
    }

    /** Connexion : compare le hash du mot de passe saisi avec celui gardé en mémoire. */
    @Override
    public void login(String identifiant, char[] motDePasse) throws AuthenticationException {
        boolean valide = hasAdmin()
                && username.equals(identifiant == null ? "" : identifiant.trim())
                && PasswordHasher.verify(motDePasse, salt, hash);
        if (!valide) {
            // Message générique : on ne dit pas ce qui est faux (EF-A03)
            throw new AuthenticationException("Identifiant ou mot de passe incorrect.");
        }
        connecte = true;
    }

    @Override
    public void changePassword(char[] ancien, char[] nouveau)
            throws AuthenticationException, ValidationException {
        if (!connecte) {
            throw new AuthenticationException("Vous devez être connecté.");
        }
        if (!PasswordHasher.verify(ancien, salt, hash)) {
            throw new AuthenticationException("Le mot de passe actuel est incorrect.");
        }
        if (nouveau.length < 8) {
            throw new ValidationException("Le nouveau mot de passe doit contenir au moins 8 caractères.");
        }
        salt = PasswordHasher.generateSalt();
        hash = PasswordHasher.hash(nouveau, salt);
    }

    /** Déconnexion. */
    @Override
    public void logout() {
        connecte = false;
    }

    /** Vrai si un admin est connecté. */
    @Override
    public boolean isLoggedIn() {
        return connecte;
    }
}