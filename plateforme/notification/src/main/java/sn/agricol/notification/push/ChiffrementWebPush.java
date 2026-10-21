package sn.agricol.notification.push;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyPair;
import java.security.SecureRandom;
import java.security.interfaces.ECPublicKey;
import java.util.Arrays;
import javax.crypto.Cipher;
import javax.crypto.KeyAgreement;
import javax.crypto.Mac;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * Chiffrement d'un message Web Push selon la RFC 8291 (aes128gcm, RFC 8188), en un seul enregistrement.
 * Seul le navigateur abonné peut lire le message : ni le service de push, ni personne d'autre.
 */
public final class ChiffrementWebPush {

    private static final int TAILLE_ENREGISTREMENT = 4096;
    private static final SecureRandom HASARD = new SecureRandom();

    private ChiffrementWebPush() {}

    public static byte[] chiffrer(byte[] message, byte[] clePubliqueNavigateur, byte[] secretAuth) {
        byte[] sel = new byte[16];
        HASARD.nextBytes(sel);
        return chiffrer(message, clePubliqueNavigateur, secretAuth, CleEc.generer(), sel);
    }

    static byte[] chiffrer(byte[] message, byte[] clePubliqueNavigateur, byte[] secretAuth, KeyPair ephemere,
                           byte[] sel) {
        if (message.length > TAILLE_ENREGISTREMENT - 17 - 86) {
            throw new IllegalArgumentException("message push trop long");
        }
        try {
            ECPublicKey navigateur = CleEc.publique(clePubliqueNavigateur);
            byte[] publiqueServeur = CleEc.octetsPublics((ECPublicKey) ephemere.getPublic());

            KeyAgreement accord = KeyAgreement.getInstance("ECDH");
            accord.init(ephemere.getPrivate());
            accord.doPhase(navigateur, true);
            byte[] secretEcdh = accord.generateSecret();

            byte[] prkCle = hmac(secretAuth, secretEcdh);
            byte[] infoCle = concat("WebPush: info".getBytes(StandardCharsets.US_ASCII), new byte[] {0},
                    clePubliqueNavigateur, publiqueServeur);
            byte[] ikm = hmac(prkCle, concat(infoCle, new byte[] {1}));

            byte[] prk = hmac(sel, ikm);
            byte[] cek = Arrays.copyOf(hmac(prk, concat("Content-Encoding: aes128gcm".getBytes(StandardCharsets.US_ASCII),
                    new byte[] {0, 1})), 16);
            byte[] nonce = Arrays.copyOf(hmac(prk, concat("Content-Encoding: nonce".getBytes(StandardCharsets.US_ASCII),
                    new byte[] {0, 1})), 12);

            Cipher aes = Cipher.getInstance("AES/GCM/NoPadding");
            aes.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(cek, "AES"), new GCMParameterSpec(128, nonce));
            byte[] chiffre = aes.doFinal(concat(message, new byte[] {2}));

            ByteBuffer corps = ByteBuffer.allocate(16 + 4 + 1 + publiqueServeur.length + chiffre.length);
            corps.put(sel).putInt(TAILLE_ENREGISTREMENT).put((byte) publiqueServeur.length).put(publiqueServeur)
                    .put(chiffre);
            return corps.array();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("chiffrement push impossible", e);
        }
    }

    private static byte[] hmac(byte[] cle, byte[] donnees) throws GeneralSecurityException {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(cle, "HmacSHA256"));
        return mac.doFinal(donnees);
    }

    private static byte[] concat(byte[]... morceaux) {
        int total = 0;
        for (byte[] morceau : morceaux) total += morceau.length;
        byte[] resultat = new byte[total];
        int position = 0;
        for (byte[] morceau : morceaux) {
            System.arraycopy(morceau, 0, resultat, position, morceau.length);
            position += morceau.length;
        }
        return resultat;
    }
}
