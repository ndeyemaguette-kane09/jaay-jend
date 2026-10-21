package sn.agricol.notification.push;

import java.math.BigInteger;
import java.security.AlgorithmParameters;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.ECPrivateKey;
import java.security.interfaces.ECPublicKey;
import java.security.spec.ECGenParameterSpec;
import java.security.spec.ECParameterSpec;
import java.security.spec.ECPoint;
import java.security.spec.ECPrivateKeySpec;
import java.security.spec.ECPublicKeySpec;
import java.util.Arrays;
import java.util.Base64;

/**
 * Clés P-256 au format du Web Push : clé publique en point non compressé de 65 octets,
 * clé privée en scalaire de 32 octets, le tout en base64url sans remplissage.
 */
public final class CleEc {

    private static final ECParameterSpec P256 = parametres();

    private CleEc() {}

    public static KeyPair generer() {
        try {
            KeyPairGenerator generateur = KeyPairGenerator.getInstance("EC");
            generateur.initialize(new ECGenParameterSpec("secp256r1"));
            return generateur.generateKeyPair();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("P-256 indisponible", e);
        }
    }

    public static byte[] octetsPublics(ECPublicKey cle) {
        byte[] point = new byte[65];
        point[0] = 0x04;
        copier(cle.getW().getAffineX(), point, 1);
        copier(cle.getW().getAffineY(), point, 33);
        return point;
    }

    public static byte[] octetsPrives(ECPrivateKey cle) {
        byte[] scalaire = new byte[32];
        copier(cle.getS(), scalaire, 0);
        return scalaire;
    }

    public static ECPublicKey publique(byte[] point) {
        if (point.length != 65 || point[0] != 0x04) {
            throw new IllegalArgumentException("clé publique P-256 non compressée attendue");
        }
        try {
            ECPoint w = new ECPoint(new BigInteger(1, Arrays.copyOfRange(point, 1, 33)),
                    new BigInteger(1, Arrays.copyOfRange(point, 33, 65)));
            return (ECPublicKey) KeyFactory.getInstance("EC").generatePublic(new ECPublicKeySpec(w, P256));
        } catch (GeneralSecurityException e) {
            throw new IllegalArgumentException("clé publique invalide", e);
        }
    }

    public static ECPrivateKey privee(byte[] scalaire) {
        try {
            return (ECPrivateKey) KeyFactory.getInstance("EC")
                    .generatePrivate(new ECPrivateKeySpec(new BigInteger(1, scalaire), P256));
        } catch (GeneralSecurityException e) {
            throw new IllegalArgumentException("clé privée invalide", e);
        }
    }

    public static byte[] decoder(String base64url) {
        return Base64.getUrlDecoder().decode(base64url.strip());
    }

    public static String encoder(byte[] octets) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(octets);
    }

    private static void copier(BigInteger valeur, byte[] cible, int debut) {
        byte[] octets = valeur.toByteArray();
        int longueur = Math.min(octets.length, 32);
        System.arraycopy(octets, octets.length - longueur, cible, debut + 32 - longueur, longueur);
    }

    private static ECParameterSpec parametres() {
        try {
            AlgorithmParameters parametres = AlgorithmParameters.getInstance("EC");
            parametres.init(new ECGenParameterSpec("secp256r1"));
            return parametres.getParameterSpec(ECParameterSpec.class);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("P-256 indisponible", e);
        }
    }
}
