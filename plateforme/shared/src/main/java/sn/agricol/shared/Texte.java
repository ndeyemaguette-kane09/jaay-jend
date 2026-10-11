package sn.agricol.shared;

import java.text.Normalizer;

public final class Texte {

    private Texte() {}

    public static String normaliser(String valeur) {
        if (valeur == null) return "";
        String sansAccent = Normalizer.normalize(valeur, Normalizer.Form.NFD)
                .replaceAll("\\p{InCombiningDiacriticalMarks}+", "");
        return sansAccent.trim().toLowerCase().replaceAll("\\s+", " ");
    }
}
