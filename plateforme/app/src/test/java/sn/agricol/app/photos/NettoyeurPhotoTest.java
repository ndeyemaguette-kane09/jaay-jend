package sn.agricol.app.photos;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.nio.charset.StandardCharsets;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class NettoyeurPhotoTest {

    private static byte[] jpegAvecGps(BufferedImage image, int orientation) throws Exception {
        ByteArrayOutputStream brut = new ByteArrayOutputStream();
        ImageIO.write(image, "jpeg", brut);
        byte[] jpeg = brut.toByteArray();

        ByteArrayOutputStream tiff = new ByteArrayOutputStream();
        DataOutputStream d = new DataOutputStream(tiff);
        d.writeBytes("MM");
        d.writeShort(42);
        d.writeInt(8);
        d.writeShort(1);
        d.writeShort(0x0112);
        d.writeShort(3);
        d.writeInt(1);
        d.writeShort(orientation);
        d.writeShort(0);
        d.writeInt(0);
        d.writeBytes("GPSLATITUDE-14.69");
        byte[] corps = tiff.toByteArray();

        ByteArrayOutputStream resultat = new ByteArrayOutputStream();
        resultat.write(jpeg, 0, 2);
        int longueur = 2 + 6 + corps.length;
        resultat.write(new byte[] {(byte) 0xFF, (byte) 0xE1, (byte) (longueur >> 8), (byte) longueur});
        resultat.write("Exif\0\0".getBytes(StandardCharsets.ISO_8859_1));
        resultat.write(corps);
        resultat.write(jpeg, 2, jpeg.length - 2);
        return resultat.toByteArray();
    }

    @Test
    @DisplayName("une photo de téléphone tenue en portrait ressort droite et sans position GPS")
    void redresseEtEffaceLesMetadonnees() throws Exception {
        BufferedImage stockee = new BufferedImage(20, 40, BufferedImage.TYPE_INT_RGB);
        byte[] photo = jpegAvecGps(stockee, 6);

        NettoyeurPhoto.PhotoPropre propre = NettoyeurPhoto.nettoyer(photo);
        BufferedImage resultat = ImageIO.read(new ByteArrayInputStream(propre.octets()));

        assertEquals(40, resultat.getWidth());
        assertEquals(20, resultat.getHeight());
        String contenu = new String(propre.octets(), StandardCharsets.ISO_8859_1);
        assertFalse(contenu.contains("Exif"));
        assertFalse(contenu.contains("GPSLATITUDE"));
    }

    @Test
    @DisplayName("un fichier qui se fait passer pour une image est refusé")
    void refuseUnFauxFichierImage() {
        assertThrows(IllegalArgumentException.class,
                () -> NettoyeurPhoto.nettoyer("<script>alert(1)</script>".getBytes(StandardCharsets.UTF_8)));
    }
}
