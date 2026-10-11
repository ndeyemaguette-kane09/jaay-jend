package sn.agricol.messagerie;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "messagerie.operateur", havingValue = "journal", matchIfMissing = true)
public class PasserelleOperateurJournal implements PasserelleOperateur {

    private static final Logger JOURNAL = LoggerFactory.getLogger(PasserelleOperateurJournal.class);

    @Override
    public void envoyer(String numero, String texte) {
        JOURNAL.info("SMS -> {} ({} caractères)", masquer(numero), texte.length());
    }

    static String masquer(String numero) {
        if (numero == null || numero.length() < 8) {
            return "***";
        }
        return numero.substring(0, 6) + "***" + numero.substring(numero.length() - 2);
    }
}
