package sn.agricol.acteurs;

public enum StatutCompte {
    ACTIF("Actif"),
    EN_ATTENTE("En attente de validation"),
    REFUSE("Refusé");

    private final String libelle;

    StatutCompte(String libelle) { this.libelle = libelle; }

    public String libelle() { return libelle; }
}
