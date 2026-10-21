package sn.agricol.app.web;

import sn.agricol.app.inscription.ServiceInscriptions.Confirmation;
import sn.agricol.shared.NumeroTelephone;

final class MessagesSecurite {

    static final String TROP_DE_DEMANDES = "Trop de tentatives depuis ce téléphone. Réessaie dans quelques minutes.";

    private MessagesSecurite() {}

    static String pourCode(Confirmation confirmation) {
        return switch (confirmation.resultat()) {
            case VALIDE -> "";
            case EXPIRE -> "Le code a expiré. Recommence pour en recevoir un nouveau.";
            case EPUISE -> "Trop de codes faux. Recommence pour en recevoir un nouveau.";
            case FAUX -> "Code faux. Il te reste " + confirmation.essaisRestants()
                    + (confirmation.essaisRestants() > 1 ? " essais." : " essai.");
        };
    }

    static String masquer(NumeroTelephone numero) {
        String chiffres = numero.format();
        return "•• •• •• " + chiffres.substring(chiffres.length() - 4, chiffres.length() - 2) + " "
                + chiffres.substring(chiffres.length() - 2);
    }
}
