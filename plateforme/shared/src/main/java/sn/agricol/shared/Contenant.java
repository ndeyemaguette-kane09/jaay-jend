package sn.agricol.shared;

import java.math.BigDecimal;

public enum Contenant {
    KG("kilo", "kilos", false, "1"),
    TONNE("tonne", "tonnes", true, "1000"),
    SAC("sac", "sacs", false, null),
    CAISSE("caisse", "caisses", true, null),
    CARTON("carton", "cartons", false, null),
    BASSINE("bassine", "bassines", true, null),
    TONNEAU("tonneau", "tonneaux", false, null),
    CHARRETTE("charrette", "charrettes", true, null);

    public static final BigDecimal POIDS_MAXIMAL_KG = new BigDecimal("2000");

    private final String singulier;
    private final String pluriel;
    private final boolean feminin;
    private final BigDecimal poidsFixeKg;

    Contenant(String singulier, String pluriel, boolean feminin, String poidsFixeKg) {
        this.singulier = singulier;
        this.pluriel = pluriel;
        this.feminin = feminin;
        this.poidsFixeKg = poidsFixeKg == null ? null : new BigDecimal(poidsFixeKg);
    }

    public String singulier() { return singulier; }

    public String pluriel() { return pluriel; }

    public boolean feminin() { return feminin; }

    public boolean poidsAPreciser() { return poidsFixeKg == null; }

    public String article() { return feminin ? "la" : "le"; }

    public String indefini() { return feminin ? "une" : "un"; }

    public BigDecimal poidsKg(BigDecimal poidsSaisi) {
        if (poidsFixeKg != null) return poidsFixeKg;
        if (poidsSaisi == null || poidsSaisi.signum() <= 0 || poidsSaisi.compareTo(POIDS_MAXIMAL_KG) > 0) {
            throw new IllegalArgumentException("indique le poids d'" + (feminin ? "une " : "un ") + singulier
                    + " en kilos");
        }
        return poidsSaisi;
    }
}
