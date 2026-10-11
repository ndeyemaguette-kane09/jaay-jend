package sn.agricol.app.photos;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

@Component
public class StockagePhotos {

    private static final long TAILLE_MAXIMALE = 6L * 1024 * 1024;

    private static final Map<String, String> TYPES = Map.of(
            "jpg", "image/jpeg",
            "png", "image/png",
            "webp", "image/webp");

    private final Path racine;

    public StockagePhotos(@Value("${agricol.photos.dossier:./donnees/photos}") String dossier) {
        this.racine = Path.of(dossier).toAbsolutePath().normalize();
    }

    public static boolean fournie(MultipartFile fichier) {
        return fichier != null && !fichier.isEmpty();
    }

    public void verifier(MultipartFile fichier) {
        if (!fournie(fichier)) return;
        NettoyeurPhoto.formatReel(octets(fichier));
    }

    public String enregistrer(UUID offreId, MultipartFile fichier) {
        return ecrire("offres/" + offreId, fichier);
    }

    public String enregistrerPortrait(UUID acteurId, MultipartFile fichier) {
        return ecrire("acteurs/" + acteurId + "-" + System.currentTimeMillis(), fichier);
    }

    private String ecrire(String base, MultipartFile fichier) {
        NettoyeurPhoto.PhotoPropre propre = NettoyeurPhoto.nettoyer(octets(fichier));
        String cle = base + "." + propre.format().extension();
        Path cible = resoudre(cle);
        try {
            Files.createDirectories(cible.getParent());
            Files.write(cible, propre.octets());
        } catch (IOException e) {
            throw new UncheckedIOException("enregistrement de la photo impossible : " + cle, e);
        }
        return cle;
    }

    private static byte[] octets(MultipartFile fichier) {
        if (fichier.getSize() > TAILLE_MAXIMALE) {
            throw new IllegalArgumentException("la photo est trop lourde (6 Mo au plus)");
        }
        try {
            return fichier.getBytes();
        } catch (IOException e) {
            throw new IllegalArgumentException("photo illisible, essaie une autre photo", e);
        }
    }

    public byte[] lire(String cle) {
        try {
            return Files.readAllBytes(resoudre(cle));
        } catch (IOException e) {
            throw new UncheckedIOException("lecture de la photo impossible : " + cle, e);
        }
    }

    public String typeDe(String cle) {
        String extension = cle.substring(cle.lastIndexOf('.') + 1);
        return TYPES.getOrDefault(extension, "application/octet-stream");
    }

    private Path resoudre(String cle) {
        Path fichier = racine.resolve(cle).normalize();
        if (!fichier.startsWith(racine)) {
            throw new IllegalArgumentException("clé de stockage invalide");
        }
        return fichier;
    }
}
