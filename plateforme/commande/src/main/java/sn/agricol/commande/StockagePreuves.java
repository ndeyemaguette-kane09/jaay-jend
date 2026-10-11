package sn.agricol.commande;

import java.util.UUID;

public interface StockagePreuves {

    String ecrire(UUID commandeId, UUID preuveId, byte[] contenu);

    byte[] lire(String cle);
}
