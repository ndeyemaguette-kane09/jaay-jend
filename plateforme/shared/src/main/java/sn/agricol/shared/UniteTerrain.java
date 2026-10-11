package sn.agricol.shared;

import java.math.BigDecimal;

public enum UniteTerrain {
    KG("kg", "1"),
    SAC("sac", "40"),
    SAC25("sac de 25 kg", "25"),
    SAC50("sac de 50 kg", "50"),
    CAISSE("caisse", "25"),
    CHARRETTE("charrette", "500"),
    TONNE("tonne", "1000");

    private final String libelle;
    private final BigDecimal facteurKg;

    UniteTerrain(String libelle, String facteurKg) {
        this.libelle = libelle;
        this.facteurKg = new BigDecimal(facteurKg);
    }

    public String libelle() { return libelle; }

    public BigDecimal facteurKg() { return facteurKg; }

    public static UniteTerrain depuisSaisie(String saisie) {
        if (saisie == null) throw new IllegalArgumentException("unite absente");
        String n = Texte.normaliser(saisie);
        if (n.endsWith("s") && n.length() > 2) n = n.substring(0, n.length() - 1);
        for (UniteTerrain u : values()) {
            if (Texte.normaliser(u.libelle).equals(n) || Texte.normaliser(u.name()).equals(n)) return u;
        }
        if (n.equals("kilo") || n.equals("kilogramme")) return KG;
        throw new IllegalArgumentException("unite inconnue : " + saisie);
    }
}
