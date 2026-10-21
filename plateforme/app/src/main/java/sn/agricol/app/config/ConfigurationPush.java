package sn.agricol.app.config;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;
import java.security.interfaces.ECPrivateKey;
import java.security.interfaces.ECPublicKey;
import java.util.Properties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import sn.agricol.notification.push.CleEc;
import sn.agricol.notification.push.ClientWebPush;
import sn.agricol.notification.push.JetonVapid;

@Configuration
public class ConfigurationPush {

    private static final Logger JOURNAL = LoggerFactory.getLogger(ConfigurationPush.class);

    /**
     * Les clés VAPID ne doivent jamais changer : un changement désabonne tous les téléphones. Sans clés fournies
     * par l'environnement, elles sont créées une fois et gardées dans le dossier des données.
     */
    @Bean
    public ClientWebPush clientWebPush(@Value("${agricol.push.cle-publique:}") String clePublique,
                                       @Value("${agricol.push.cle-privee:}") String clePrivee,
                                       @Value("${agricol.push.fichier-cles:./donnees/cles-push.properties}") String fichier,
                                       @Value("${agricol.push.contact:mailto:contact@jaay-jend.sn}") String contact)
            throws IOException {
        if (clePublique.isBlank() || clePrivee.isBlank()) {
            Properties cles = lireOuCreer(Path.of(fichier));
            clePublique = cles.getProperty("publique");
            clePrivee = cles.getProperty("privee");
        }
        ECPublicKey publique = CleEc.publique(CleEc.decoder(clePublique));
        ECPrivateKey privee = CleEc.privee(CleEc.decoder(clePrivee));
        return new ClientWebPush(new JetonVapid(privee, publique, contact));
    }

    private static Properties lireOuCreer(Path fichier) throws IOException {
        Properties cles = new Properties();
        if (Files.exists(fichier)) {
            try (InputStream entree = Files.newInputStream(fichier)) {
                cles.load(entree);
            }
            return cles;
        }
        KeyPair paire = CleEc.generer();
        cles.setProperty("publique", CleEc.encoder(CleEc.octetsPublics((ECPublicKey) paire.getPublic())));
        cles.setProperty("privee", CleEc.encoder(CleEc.octetsPrives((ECPrivateKey) paire.getPrivate())));
        if (fichier.getParent() != null) Files.createDirectories(fichier.getParent());
        try (OutputStream sortie = Files.newOutputStream(fichier)) {
            cles.store(sortie, "Cles VAPID Jaay-Jend, a sauvegarder avec les donnees");
        }
        JOURNAL.warn("clés push créées dans {}", fichier.toAbsolutePath());
        return cles;
    }
}
