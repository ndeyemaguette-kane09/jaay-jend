package sn.agricol.shared;

import java.math.BigDecimal;
import java.util.Set;

public enum UniteTerrain {
    KG("kg", "1"),
    SAC25("sac de 25 kg", "25"),
    SAC50("sac de 50 kg", "50"),
    SAC100("sac de 100 kg", "100"),
    TONNE("tonne", "1000");

    private static final Set<String> CONTENANTS_SANS_POIDS =
            Set.of("sac", "caisse", "carton", "bassine", "tonneau", "charrette");

    private final String libelle;
    private final BigDecimal facteurKg;

    UniteTerrain(String libelle, String facteurKg) {
        this.libelle = libelle;
        this.facteurKg = new BigDecimal(facteurKg);
    }

    public String libelle() { return libelle; }
    public BigDecimal facteurKg() { return facteurKg; }

    /**
     * Aucun contenant n'a de poids standard : un sac, une caisse ou un carton sans poids explicite est refusé.
     */
    public static UniteTerrain depuisSaisie(String saisie) {
        if (saisie == null) throw new IllegalArgumentException("unite absente");
        String n = Texte.normaliser(saisie);
        if (n.endsWith("s") && n.length() > 2) n = n.substring(0, n.length() - 1);
        if (n.endsWith("x") && n.length() > 2) n = n.substring(0, n.length() - 1);
        for (UniteTerrain u : values()) {
            if (Texte.normaliser(u.libelle).equals(n) || Texte.normaliser(u.name()).equals(n)) return u;
        }
        if (n.equals("kilo") || n.equals("kilogramme")) return KG;
        if (CONTENANTS_SANS_POIDS.contains(n)) {
            throw new IllegalArgumentException("precise le poids : SAC25, SAC50, SAC100 ou KG");
        }
        throw new IllegalArgumentException("unite inconnue : " + saisie);
    }
}
