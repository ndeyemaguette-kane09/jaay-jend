package sn.agricol.notification.android;

import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

public final class SignatureWebhook {

    public static final Duration TOLERANCE = Duration.ofMinutes(5);

    private SignatureWebhook() {}

    public static String calculer(String cle, String corps, String horodatage) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(cle.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal((corps + horodatage).getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException | InvalidKeyException e) {
            throw new IllegalStateException("HMAC-SHA256 indisponible", e);
        }
    }

    public static boolean valide(String cle, String corps, String horodatage, String signature, Instant maintenant) {
        if (cle == null || cle.isBlank() || corps == null || horodatage == null || signature == null) {
            return false;
        }
        long secondes;
        try {
            secondes = Long.parseLong(horodatage.trim());
        } catch (NumberFormatException e) {
            return false;
        }
        Duration ecart = Duration.between(Instant.ofEpochSecond(secondes), maintenant).abs();
        if (ecart.compareTo(TOLERANCE) > 0) {
            return false;
        }
        byte[] attendue = calculer(cle, corps, horodatage.trim()).getBytes(StandardCharsets.US_ASCII);
        byte[] recue = signature.trim().toLowerCase().getBytes(StandardCharsets.US_ASCII);
        return MessageDigest.isEqual(attendue, recue);
    }
}
