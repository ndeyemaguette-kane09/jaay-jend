package sn.agricol.app.web;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import org.springframework.web.multipart.MultipartFile;
import sn.agricol.commande.domaine.ControlePreuves;
import sn.agricol.commande.domaine.PiecesLivraison;

final class AssemblagePreuves {

    private AssemblagePreuves() {}

    static PiecesLivraison assembler(List<MultipartFile> photos, String signature,
                                     String receptionnaire) throws IOException {
        List<byte[]> octets = new ArrayList<>();
        if (photos != null) {
            for (MultipartFile photo : photos) {
                if (!photo.isEmpty()) {
                    octets.add(photo.getBytes());
                }
            }
        }
        return new PiecesLivraison(octets, ControlePreuves.decoderSignature(signature), receptionnaire);
    }
}
