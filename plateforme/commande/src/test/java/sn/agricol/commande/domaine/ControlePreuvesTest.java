package sn.agricol.commande.domaine;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Base64;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ControlePreuvesTest {

    private static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 1};
    private static final byte[] PNG = {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0, 1};

    private PiecesLivraison pieces(List<byte[]> photos, byte[] signature, String nom) {
        return new PiecesLivraison(photos, signature, nom);
    }

    @Test
    @DisplayName("une livraison avec une photo, une signature et un nom est acceptée")
    void accepteUneLivraisonComplete() {
        assertDoesNotThrow(() -> ControlePreuves.verifier(pieces(List.of(JPEG), PNG, "Awa Diop")));
    }

    @Test
    @DisplayName("sans photo, la livraison est refusée")
    void refuseSansPhoto() {
        assertThrows(IllegalArgumentException.class,
                () -> ControlePreuves.verifier(pieces(List.of(), PNG, "Awa Diop")));
    }

    @Test
    @DisplayName("sans signature, la livraison est refusée")
    void refuseSansSignature() {
        assertThrows(IllegalArgumentException.class,
                () -> ControlePreuves.verifier(pieces(List.of(JPEG), null, "Awa Diop")));
    }

    @Test
    void refuseUnNomVide() {
        assertThrows(IllegalArgumentException.class,
                () -> ControlePreuves.verifier(pieces(List.of(JPEG), PNG, "  ")));
    }

    @Test
    void refuseSixPhotos() {
        List<byte[]> six = Collections.nCopies(6, JPEG);
        assertThrows(IllegalArgumentException.class,
                () -> ControlePreuves.verifier(pieces(six, PNG, "Awa Diop")));
    }

    @Test
    @DisplayName("le format se lit dans les octets : du texte renommé en photo est refusé")
    void refuseUnFichierQuiNEstPasUneImage() {
        byte[] texte = "<script>alert(1)</script>".getBytes();
        assertThrows(IllegalArgumentException.class,
                () -> ControlePreuves.verifier(pieces(List.of(texte), PNG, "Awa Diop")));
    }

    @Test
    void refuseUneSignatureQuiNEstPasUnPng() {
        assertThrows(IllegalArgumentException.class,
                () -> ControlePreuves.verifier(pieces(List.of(JPEG), JPEG, "Awa Diop")));
    }

    @Test
    void refuseUnePhotoTropLourde() {
        byte[] lourde = new byte[ControlePreuves.OCTETS_PHOTO_MAX + 1];
        System.arraycopy(JPEG, 0, lourde, 0, JPEG.length);
        assertThrows(IllegalArgumentException.class,
                () -> ControlePreuves.verifier(pieces(List.of(lourde), PNG, "Awa Diop")));
    }

    @Test
    void reconnaitLesFormats() {
        assertEquals("image/jpeg", ControlePreuves.typeMime(JPEG));
        assertEquals("image/png", ControlePreuves.typeMime(PNG));
        assertNull(ControlePreuves.typeMime(new byte[] {1, 2, 3}));
    }

    @Test
    void decodeLaSignatureEnvoyeeParLeNavigateur() {
        String donnees = "data:image/png;base64," + Base64.getEncoder().encodeToString(PNG);
        assertArrayEquals(PNG, ControlePreuves.decoderSignature(donnees));
    }

    @Test
    void refuseUneSignatureIllisible() {
        assertThrows(IllegalArgumentException.class, () -> ControlePreuves.decoderSignature(null));
        assertThrows(IllegalArgumentException.class, () -> ControlePreuves.decoderSignature("abc"));
        assertThrows(IllegalArgumentException.class,
                () -> ControlePreuves.decoderSignature("data:image/png;base64,@@@"));
    }

    @Test
    @DisplayName("l'empreinte SHA-256 est stable et sensible au moindre octet")
    void calculeLEmpreinte() {
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
                ControlePreuves.empreinte("abc".getBytes()));
        assertEquals(64, ControlePreuves.empreinte(JPEG).length());
    }
}
