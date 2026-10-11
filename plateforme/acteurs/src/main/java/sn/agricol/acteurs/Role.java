package sn.agricol.acteurs;

public enum Role {
    PRODUCTEUR("Agriculteur", true),
    ACHETEUR("Acheteur", true),
    TRANSPORTEUR("Transporteur", true),
    GESTIONNAIRE_STOCK("Gestionnaire de stock", false),
    RELAIS("Agent relais", false),
    ADMIN("Administration", false);

    private final String libelle;
    private final boolean inscriptionLibre;

    Role(String libelle, boolean inscriptionLibre) {
        this.libelle = libelle;
        this.inscriptionLibre = inscriptionLibre;
    }

    public String libelle() { return libelle; }

    public boolean inscriptionLibre() { return inscriptionLibre; }
}
