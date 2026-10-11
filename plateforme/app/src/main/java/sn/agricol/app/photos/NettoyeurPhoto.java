package sn.agricol.app.photos;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Iterator;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.ImageOutputStream;

public final class NettoyeurPhoto {

    public enum Format {
        JPEG("jpg", "image/jpeg"), PNG("png", "image/png");

        private final String extension;
        private final String typeMime;

        Format(String extension, String typeMime) {
            this.extension = extension;
            this.typeMime = typeMime;
        }

        public String extension() { return extension; }
        public String typeMime() { return typeMime; }
    }

    public record PhotoPropre(byte[] octets, Format format) {}

    public static final int COTE_MAXIMAL = 2000;
    private static final int PIXELS_MAXIMUM = 50_000_000;
    private static final float QUALITE_JPEG = 0.88f;

    private NettoyeurPhoto() {}

    public static Format formatReel(byte[] octets) {
        if (octets.length >= 3 && (octets[0] & 0xFF) == 0xFF && (octets[1] & 0xFF) == 0xD8 && (octets[2] & 0xFF) == 0xFF) {
            return Format.JPEG;
        }
        byte[] signaturePng = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A};
        if (octets.length >= 8) {
            boolean png = true;
            for (int i = 0; i < 8; i++) {
                png &= octets[i] == signaturePng[i];
            }
            if (png) return Format.PNG;
        }
        throw new IllegalArgumentException("la photo doit être une image JPEG ou PNG");
    }

    public static PhotoPropre nettoyer(byte[] octets) {
        Format format = formatReel(octets);
        BufferedImage image = lire(octets);
        if (format == Format.JPEG) {
            image = redresser(image, orientationExif(octets));
        }
        image = reduire(image, format);
        return new PhotoPropre(ecrire(image, format), format);
    }

    private static BufferedImage lire(byte[] octets) {
        try (ImageInputStream entree = ImageIO.createImageInputStream(new ByteArrayInputStream(octets))) {
            Iterator<ImageReader> lecteurs = ImageIO.getImageReaders(entree);
            if (!lecteurs.hasNext()) {
                throw new IllegalArgumentException("photo illisible");
            }
            ImageReader lecteur = lecteurs.next();
            try {
                lecteur.setInput(entree, true, true);
                long pixels = (long) lecteur.getWidth(0) * lecteur.getHeight(0);
                if (pixels > PIXELS_MAXIMUM) {
                    throw new IllegalArgumentException("la photo est trop grande");
                }
                return lecteur.read(0);
            } finally {
                lecteur.dispose();
            }
        } catch (IOException e) {
            throw new IllegalArgumentException("photo illisible, essaie une autre photo", e);
        }
    }

    static int orientationExif(byte[] jpeg) {
        int position = 2;
        while (position + 4 <= jpeg.length) {
            if ((jpeg[position] & 0xFF) != 0xFF) return 1;
            int marqueur = jpeg[position + 1] & 0xFF;
            if (marqueur == 0xDA || marqueur == 0xD9) return 1;
            int longueur = ((jpeg[position + 2] & 0xFF) << 8) | (jpeg[position + 3] & 0xFF);
            int debut = position + 4;
            if (marqueur == 0xE1 && debut + 6 <= jpeg.length && jpeg[debut] == 'E' && jpeg[debut + 1] == 'x'
                    && jpeg[debut + 2] == 'i' && jpeg[debut + 3] == 'f') {
                return orientationTiff(jpeg, debut + 6, Math.min(jpeg.length, position + 2 + longueur));
            }
            position += 2 + longueur;
        }
        return 1;
    }

    private static int orientationTiff(byte[] o, int tiff, int fin) {
        if (tiff + 8 > fin) return 1;
        boolean petitBoutiste = o[tiff] == 'I' && o[tiff + 1] == 'I';
        int premierRepertoire = tiff + entier32(o, tiff + 4, petitBoutiste);
        if (premierRepertoire + 2 > fin || premierRepertoire < tiff) return 1;
        int entrees = entier16(o, premierRepertoire, petitBoutiste);
        for (int i = 0; i < entrees; i++) {
            int entree = premierRepertoire + 2 + i * 12;
            if (entree + 12 > fin) return 1;
            if (entier16(o, entree, petitBoutiste) == 0x0112) {
                int valeur = entier16(o, entree + 8, petitBoutiste);
                return valeur >= 1 && valeur <= 8 ? valeur : 1;
            }
        }
        return 1;
    }

    private static int entier16(byte[] o, int i, boolean petitBoutiste) {
        return petitBoutiste ? (o[i] & 0xFF) | ((o[i + 1] & 0xFF) << 8) : ((o[i] & 0xFF) << 8) | (o[i + 1] & 0xFF);
    }

    private static int entier32(byte[] o, int i, boolean petitBoutiste) {
        return petitBoutiste
                ? (o[i] & 0xFF) | ((o[i + 1] & 0xFF) << 8) | ((o[i + 2] & 0xFF) << 16) | ((o[i + 3] & 0xFF) << 24)
                : ((o[i] & 0xFF) << 24) | ((o[i + 1] & 0xFF) << 16) | ((o[i + 2] & 0xFF) << 8) | (o[i + 3] & 0xFF);
    }

    static BufferedImage redresser(BufferedImage image, int orientation) {
        if (orientation <= 1 || orientation > 8) return image;
        int l = image.getWidth();
        int h = image.getHeight();
        boolean pivote = orientation >= 5;
        AffineTransform t = new AffineTransform();
        switch (orientation) {
            case 2 -> { t.translate(l, 0); t.scale(-1, 1); }
            case 3 -> { t.translate(l, h); t.rotate(Math.PI); }
            case 4 -> { t.translate(0, h); t.scale(1, -1); }
            case 5 -> { t.rotate(Math.PI / 2); t.scale(1, -1); }
            case 6 -> { t.translate(h, 0); t.rotate(Math.PI / 2); }
            case 7 -> { t.scale(-1, 1); t.translate(-h, 0); t.translate(0, l); t.rotate(-Math.PI / 2); }
            case 8 -> { t.translate(0, l); t.rotate(-Math.PI / 2); }
            default -> { return image; }
        }
        BufferedImage droite = new BufferedImage(pivote ? h : l, pivote ? l : h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = droite.createGraphics();
        g.drawImage(image, t, null);
        g.dispose();
        return droite;
    }

    private static BufferedImage reduire(BufferedImage image, Format format) {
        int l = image.getWidth();
        int h = image.getHeight();
        double echelle = Math.min(1.0, (double) COTE_MAXIMAL / Math.max(l, h));
        int nl = Math.max(1, (int) Math.round(l * echelle));
        int nh = Math.max(1, (int) Math.round(h * echelle));
        int type = format == Format.PNG ? BufferedImage.TYPE_INT_ARGB : BufferedImage.TYPE_INT_RGB;
        BufferedImage copie = new BufferedImage(nl, nh, type);
        Graphics2D g = copie.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        if (format == Format.JPEG) {
            g.setColor(java.awt.Color.WHITE);
            g.fillRect(0, 0, nl, nh);
        }
        g.drawImage(image, 0, 0, nl, nh, null);
        g.dispose();
        return copie;
    }

    private static byte[] ecrire(BufferedImage image, Format format) {
        ByteArrayOutputStream sortie = new ByteArrayOutputStream();
        try {
            if (format == Format.PNG) {
                ImageIO.write(image, "png", sortie);
                return sortie.toByteArray();
            }
            ImageWriter redacteur = ImageIO.getImageWritersByFormatName("jpeg").next();
            ImageWriteParam reglages = redacteur.getDefaultWriteParam();
            reglages.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
            reglages.setCompressionQuality(QUALITE_JPEG);
            try (ImageOutputStream flux = ImageIO.createImageOutputStream(sortie)) {
                redacteur.setOutput(flux);
                redacteur.write(null, new IIOImage(image, null, null), reglages);
            } finally {
                redacteur.dispose();
            }
            return sortie.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("enregistrement de la photo impossible", e);
        }
    }
}
