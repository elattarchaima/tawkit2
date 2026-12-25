package com.tawkit.model;

public class Admin {

    private int id;
    private String username;
    private String passwordHash;   // jamais le mot de passe en clair (RG-06)
    private String salt;

    public Admin() {
    }

    public Admin(String username, String passwordHash, String salt) {
        this.username = username;
        this.passwordHash = passwordHash;
        this.salt = salt;
    }

    /** Remplace le hash et le sel par les nouvelles valeurs. */
    public void changePassword(String newPasswordHash, String newSalt) {
        this.passwordHash = newPasswordHash;
        this.salt = newSalt;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }

    public String getSalt() { return salt; }
    public void setSalt(String salt) { this.salt = salt; }

    @Override
    public String toString() {
        // on n'affiche jamais le hash ni le sel
        return "Admin [id=" + id + ", username=" + username + "]";
    }
}
