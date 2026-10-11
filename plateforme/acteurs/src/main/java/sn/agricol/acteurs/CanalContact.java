package sn.agricol.acteurs;

public enum CanalContact {
    SMS("SMS"),
    APPEL("Appel téléphonique");

    private final String libelle;

    CanalContact(String libelle) { this.libelle = libelle; }

    public String libelle() { return libelle; }
}
