package sn.agricol.commande.domaine;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.Base64;
import java.util.HexFormat;

public final class ControlePreuves {

    public static final int PHOTOS_MAX = 5;
    public static final int OCTETS_PHOTO_MAX = 5 * 1024 * 1024;
    public static final int OCTETS_SIGNATURE_MAX = 512 * 1024;
    public static final int NOM_RECEPTIONNAIRE_MAX = 120;

    public static final String JPEG = "image/jpeg";
    public static final String PNG = "image/png";

    private static final String PREFIXE_SIGNATURE = "data:image/png;base64,";
    private static final byte[] ENTETE_PNG = {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};

    private ControlePreuves() {}

    public static void verifier(PiecesLivraison pieces) {
        if (pieces.photos().isEmpty()) {
            throw new IllegalArgumentException("au moins une photo de la livraison est obligatoire");
        }
        if (pieces.photos().size() > PHOTOS_MAX) {
            throw new IllegalArgumentException("cinq photos au maximum par livraison");
        }
        for (byte[] photo : pieces.photos()) {
            if (photo == null || photo.length == 0) {
                throw new IllegalArgumentException("une des photos est vide");
            }
            if (photo.length > OCTETS_PHOTO_MAX) {
                throw new IllegalArgumentException("une des photos dépasse 5 Mo");
            }
            if (typeMime(photo) == null) {
                throw new IllegalArgumentException("format de photo refusé : JPEG ou PNG uniquement");
            }
        }
        byte[] signature = pieces.signature();
        if (signature == null || signature.length == 0) {
            throw new IllegalArgumentException("la signature du réceptionnaire est obligatoire");
        }
        if (signature.length > OCTETS_SIGNATURE_MAX || !PNG.equals(typeMime(signature))) {
            throw new IllegalArgumentException("signature illisible");
        }
        String nom = pieces.receptionnaire();
        if (nom == null || nom.isBlank()) {
            throw new IllegalArgumentException("le nom du réceptionnaire est obligatoire");
        }
        if (nom.strip().length() > NOM_RECEPTIONNAIRE_MAX) {
            throw new IllegalArgumentException("le nom du réceptionnaire dépasse 120 caractères");
        }
    }

    public static String typeMime(byte[] octets) {
        if (octets.length >= 3 && (octets[0] & 0xFF) == 0xFF && (octets[1] & 0xFF) == 0xD8
                && (octets[2] & 0xFF) == 0xFF) {
            return JPEG;
        }
        if (octets.length >= ENTETE_PNG.length
                && Arrays.equals(Arrays.copyOf(octets, ENTETE_PNG.length), ENTETE_PNG)) {
            return PNG;
        }
        return null;
    }

    public static byte[] decoderSignature(String donnees) {
        if (donnees == null || !donnees.startsWith(PREFIXE_SIGNATURE)
                || donnees.length() > OCTETS_SIGNATURE_MAX * 2) {
            throw new IllegalArgumentException("signature absente ou illisible");
        }
        try {
            return Base64.getDecoder().decode(donnees.substring(PREFIXE_SIGNATURE.length()));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("signature absente ou illisible");
        }
    }

    public static String empreinte(byte[] octets) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(octets));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 indisponible", e);
        }
    }
}
