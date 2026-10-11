package sn.agricol.marche.domaine;

public enum Rejet {
    FILIERE_DIFFERENTE("filière différente"),
    QUALITE_INSUFFISANTE("qualité en dessous de la demande"),
    HORS_FENETRE("disponible hors de la fenêtre de livraison"),
    TROP_LOIN("au-delà du rayon accepté"),
    QUANTITE_NEGLIGEABLE("moins de 10 % du besoin");

    private final String motif;

    Rejet(String motif) { this.motif = motif; }

    public String motif() { return motif; }
}
