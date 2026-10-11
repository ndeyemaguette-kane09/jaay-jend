package sn.agricol.marche;

import java.security.SecureRandom;

public class GenerateurReference {

    private static final char[] ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789".toCharArray();
    private static final SecureRandom TIRAGE = new SecureRandom();

    public String suivante(String prefixe) {
        StringBuilder suffixe = new StringBuilder();
        for (int i = 0; i < 4; i++) {
            suffixe.append(ALPHABET[TIRAGE.nextInt(ALPHABET.length)]);
        }
        return prefixe + suffixe;
    }
}
