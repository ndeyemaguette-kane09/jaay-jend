package sn.agricol.commande.domaine;

import java.util.List;

public record PiecesLivraison(List<byte[]> photos, byte[] signature, String receptionnaire) {

    public PiecesLivraison {
        photos = photos == null ? List.of() : List.copyOf(photos);
    }
}
