package com.tawkit.service;

import com.tawkit.exception.AuthenticationException;
import com.tawkit.exception.ValidationException;

/**
 * Contrat du service d'authentification (EF-A01 à EF-A07).
 */
public interface AuthService {

    /** Indique si un administrateur existe déjà (sinon : assistant de premier lancement). */
    boolean hasAdmin();

    /** Crée le premier compte administrateur (EF-A06). */
    void createFirstAdmin(String username, char[] password) throws ValidationException;

    /** Vérifie l'identifiant et le mot de passe (EF-A01, EF-A03). */
    void login(String username, char[] password) throws AuthenticationException;

    /** Change le mot de passe de l'administrateur connecté (EF-A05). */
    void changePassword(char[] oldPassword, char[] newPassword)
            throws AuthenticationException, ValidationException;

    /** Déconnecte l'administrateur. */
    void logout();

    /** Indique si un administrateur est connecté. */
    boolean isLoggedIn();
}
