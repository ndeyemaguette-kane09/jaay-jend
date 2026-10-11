package sn.agricol.shared;

import java.util.List;

public enum Filiere {
    OIGNON("oignon", 120),
    TOMATE("tomate", 5),
    ARACHIDE("arachide", 180),
    MAIS("maïs", 180),
    PIMENT("piment", 10),
    POMME_DE_TERRE("pomme de terre", 60, "pomme", "pommedeterre", "pdt");

    private final String libelle;
    private final int joursConservationSansFroid;
    private final List<String> alias;

    Filiere(String libelle, int joursConservationSansFroid, String... alias) {
        this.libelle = libelle;
        this.joursConservationSansFroid = joursConservationSansFroid;
        this.alias = List.of(alias);
    }

    public String libelle() { return libelle; }

    public int joursConservationSansFroid() { return joursConservationSansFroid; }

    public static Filiere depuisSaisie(String saisie) {
        if (saisie == null) throw new IllegalArgumentException("filiere absente");
        String n = Texte.normaliser(saisie);
        for (Filiere f : values()) {
            if (Texte.normaliser(f.libelle).equals(n) || Texte.normaliser(f.name()).equals(n)) return f;
            for (String autre : f.alias) {
                if (Texte.normaliser(autre).equals(n)) return f;
            }
        }
        throw new IllegalArgumentException("filiere inconnue : " + saisie);
    }
}
