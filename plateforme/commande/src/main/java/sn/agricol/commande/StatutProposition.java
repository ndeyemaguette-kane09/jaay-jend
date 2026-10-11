package sn.agricol.commande;

public enum StatutProposition {
    ENVOYEE("En attente de réponse"),
    ACCEPTEE("Acceptée"),
    REFUSEE("Refusée"),
    EXPIREE("Expirée");

    private final String libelle;

    StatutProposition(String libelle) { this.libelle = libelle; }

    public String libelle() { return libelle; }
}
