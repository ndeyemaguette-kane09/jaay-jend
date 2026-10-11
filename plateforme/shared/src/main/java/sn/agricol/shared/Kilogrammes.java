package sn.agricol.shared;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

public final class Kilogrammes implements Comparable<Kilogrammes> {

    public static final Kilogrammes ZERO = new Kilogrammes(BigDecimal.ZERO);

    private final BigDecimal valeur;

    private Kilogrammes(BigDecimal valeur) {
        this.valeur = valeur.setScale(3, RoundingMode.HALF_UP);
    }

    public static Kilogrammes de(BigDecimal kg) {
        if (kg.signum() < 0) throw new IllegalArgumentException("quantite negative");
        return new Kilogrammes(kg);
    }

    public static Kilogrammes de(long kg) { return de(BigDecimal.valueOf(kg)); }

    public static Kilogrammes depuis(BigDecimal quantite, UniteTerrain unite) {
        return de(quantite.multiply(unite.facteurKg()));
    }

    public Kilogrammes plus(Kilogrammes autre) { return new Kilogrammes(valeur.add(autre.valeur)); }

    public Kilogrammes moins(Kilogrammes autre) { return de(valeur.subtract(autre.valeur)); }

    public boolean couvre(Kilogrammes besoin) { return valeur.compareTo(besoin.valeur) >= 0; }

    public BigDecimal en(UniteTerrain unite) {
        return valeur.divide(unite.facteurKg(), 2, RoundingMode.HALF_UP);
    }

    public BigDecimal valeur() { return valeur; }

    public Fcfa valorise(Fcfa prixParKg) { return prixParKg.multiplie(valeur); }

    public BigDecimal ratioCouverture(Kilogrammes besoin) {
        if (besoin.valeur.signum() == 0) return BigDecimal.ONE;
        BigDecimal r = valeur.divide(besoin.valeur, 4, RoundingMode.HALF_UP);
        return r.compareTo(BigDecimal.ONE) > 0 ? BigDecimal.ONE : r;
    }

    @Override public int compareTo(Kilogrammes autre) { return valeur.compareTo(autre.valeur); }

    @Override public boolean equals(Object o) {
        return o instanceof Kilogrammes k && valeur.compareTo(k.valeur) == 0;
    }

    @Override public int hashCode() { return Objects.hash(valeur.stripTrailingZeros()); }

    @Override public String toString() {
        return valeur.stripTrailingZeros().toPlainString() + " kg";
    }
}
