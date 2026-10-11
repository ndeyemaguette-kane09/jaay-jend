package sn.agricol.commande;

public enum StatutCommande {
    CONFIRMEE("Confirmée par le producteur", 0),
    TRANSPORT_AFFECTE("Transport organisé", 1),
    LIVREE("Livrée, à vérifier", 2),
    RECEPTION_CONSTATEE("Réception validée", 3),
    CONTESTEE("En litige", 3),
    SOLDEE("Terminée", 4),
    ANNULEE("Annulée", -1);

    private final String libelle;
    private final int rang;

    StatutCommande(String libelle, int rang) {
        this.libelle = libelle;
        this.rang = rang;
    }

    public String libelle() { return libelle; }

    public int rang() { return rang; }

    public boolean annulationSansPenalite() { return this == CONFIRMEE; }

    public boolean annulable() {
        return this == CONFIRMEE || this == TRANSPORT_AFFECTE || this == LIVREE;
    }
}
