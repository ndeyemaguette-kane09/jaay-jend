package sn.agricol.shared;

import java.util.Objects;

public final class NumeroTelephone {

    private static final String INDICATIF_SENEGAL = "221";
    private static final int LONGUEUR_NATIONALE = 9;

    private final String valeur;

    private NumeroTelephone(String valeur) { this.valeur = valeur; }

    public static NumeroTelephone de(String saisie) {
        if (saisie == null) throw new IllegalArgumentException("numero absent");
        String chiffres = saisie.replaceAll("[^0-9+]", "");
        if (chiffres.startsWith("+")) chiffres = chiffres.substring(1);
        if (chiffres.startsWith("00")) chiffres = chiffres.substring(2);
        if (chiffres.startsWith(INDICATIF_SENEGAL) && chiffres.length() == INDICATIF_SENEGAL.length() + LONGUEUR_NATIONALE) {
            chiffres = chiffres.substring(INDICATIF_SENEGAL.length());
        }
        if (chiffres.length() != LONGUEUR_NATIONALE) {
            throw new IllegalArgumentException("numero invalide : " + saisie);
        }
        if (!chiffres.startsWith("7")) {
            throw new IllegalArgumentException("numero mobile attendu : " + saisie);
        }
        return new NumeroTelephone("+" + INDICATIF_SENEGAL + chiffres);
    }

    public String format() { return valeur; }

    public String national() { return valeur.substring(4); }

    @Override public boolean equals(Object o) {
        return o instanceof NumeroTelephone n && valeur.equals(n.valeur);
    }

    @Override public int hashCode() { return Objects.hash(valeur); }

    @Override public String toString() { return valeur; }
}
