package sn.agricol.notification.domaine;

import sn.agricol.shared.NumeroTelephone;

public interface PasserelleSms {
    void envoyer(NumeroTelephone destinataire, String message);
}
