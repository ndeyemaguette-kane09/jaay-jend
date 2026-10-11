package sn.agricol.commande;

import java.security.SecureRandom;

public class GenerateurCode {

    private static final char[] ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789".toCharArray();
    private static final SecureRandom TIRAGE = new SecureRandom();

    public String suivant() {
        StringBuilder code = new StringBuilder();
        for (int i = 0; i < 4; i++) {
            code.append(ALPHABET[TIRAGE.nextInt(ALPHABET.length)]);
        }
        return code.toString();
    }
}
