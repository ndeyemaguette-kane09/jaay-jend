package sn.agricol.shared;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

public final class Fcfa implements Comparable<Fcfa> {

    public static final Fcfa ZERO = new Fcfa(BigDecimal.ZERO);

    private final BigDecimal montant;

    private Fcfa(BigDecimal montant) {
        this.montant = montant.setScale(0, RoundingMode.HALF_UP);
    }

    public static Fcfa de(long montant) { return new Fcfa(BigDecimal.valueOf(montant)); }

    public static Fcfa de(BigDecimal montant) { return new Fcfa(montant); }

    public Fcfa plus(Fcfa autre) { return new Fcfa(montant.add(autre.montant)); }

    public Fcfa moins(Fcfa autre) { return new Fcfa(montant.subtract(autre.montant)); }

    public Fcfa multiplie(BigDecimal facteur) { return new Fcfa(montant.multiply(facteur)); }

    public Fcfa pourcentage(BigDecimal taux) {
        return new Fcfa(montant.multiply(taux).divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP));
    }

    public BigDecimal valeur() { return montant; }

    public long enEntier() { return montant.longValueExact(); }

    @Override public int compareTo(Fcfa autre) { return montant.compareTo(autre.montant); }

    @Override public boolean equals(Object o) {
        return o instanceof Fcfa f && montant.compareTo(f.montant) == 0;
    }

    @Override public int hashCode() { return Objects.hash(montant.stripTrailingZeros()); }

    @Override public String toString() { return montant.toPlainString() + " FCFA"; }
}
