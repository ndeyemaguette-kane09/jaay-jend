package sn.agricol.notification.domaine;

import java.text.Normalizer;
import java.util.Map;

/**
 * Un SMS part en alphabet GSM 7 bits, 160 caractères au plus. Un seul caractère hors de cet alphabet
 * (ë, ç, ê, …) fait passer tout le message en Unicode, limité à 70 caractères, et triple le coût.
 */
public final class TexteSms {

    public static final int LONGUEUR_MAXIMALE = 160;

    private static final String ALPHABET_GSM =
            "@£$¥èéùìòÇ\nØø\rÅåΔ_ΦΓΛΩΠΨΣΘΞÆæßÉ !\"#¤%&'()*+,-./0123456789:;<=>?"
                    + "¡ABCDEFGHIJKLMNOPQRSTUVWXYZÄÖÑÜ§¿abcdefghijklmnopqrstuvwxyzäöñüà";
    private static final String EXTENSION_GSM = "^{}\\[~]|€";
    private static final String SUITE = "...";

    private static final Map<Character, String> EQUIVALENTS = Map.ofEntries(
            Map.entry('…', "..."),
            Map.entry('’', "'"), Map.entry('‘', "'"),
            Map.entry('“', "\""), Map.entry('”', "\""), Map.entry('«', "\""), Map.entry('»', "\""),
            Map.entry('–', "-"), Map.entry('—', "-"),
            Map.entry('œ', "oe"), Map.entry('Œ', "OE"),
            Map.entry(' ', " "), Map.entry(' ', " "), Map.entry('\t', " "));

    private TexteSms() {}

    public static String preparer(String texte) {
        String converti = versAlphabetGsm(texte == null ? "" : texte);
        if (longueur(converti) <= LONGUEUR_MAXIMALE) {
            return converti;
        }
        StringBuilder coupe = new StringBuilder();
        int place = LONGUEUR_MAXIMALE - SUITE.length();
        for (char c : converti.toCharArray()) {
            int poids = EXTENSION_GSM.indexOf(c) >= 0 ? 2 : 1;
            if (place < poids) break;
            coupe.append(c);
            place -= poids;
        }
        return coupe.toString().stripTrailing() + SUITE;
    }

    public static int longueur(String texte) {
        int total = 0;
        for (char c : texte.toCharArray()) {
            total += EXTENSION_GSM.indexOf(c) >= 0 ? 2 : 1;
        }
        return total;
    }

    static String versAlphabetGsm(String texte) {
        StringBuilder resultat = new StringBuilder(texte.length());
        for (char c : texte.toCharArray()) {
            if (ALPHABET_GSM.indexOf(c) >= 0 || EXTENSION_GSM.indexOf(c) >= 0) {
                resultat.append(c);
                continue;
            }
            String equivalent = EQUIVALENTS.get(c);
            if (equivalent != null) {
                resultat.append(equivalent);
                continue;
            }
            String sansAccent = Normalizer.normalize(String.valueOf(c), Normalizer.Form.NFD)
                    .replaceAll("\\p{M}", "");
            boolean representable = !sansAccent.isEmpty() && sansAccent.chars()
                    .allMatch(x -> ALPHABET_GSM.indexOf(x) >= 0);
            resultat.append(representable ? sansAccent : "?");
        }
        return resultat.toString();
    }
}
