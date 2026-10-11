package sn.agricol.app.preuves;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import sn.agricol.commande.StockagePreuves;

@Component
@ConditionalOnProperty(name = "agricol.preuves.stockage", havingValue = "disque", matchIfMissing = true)
public class StockagePreuvesDisque implements StockagePreuves {

    private final Path racine;

    public StockagePreuvesDisque(@Value("${agricol.preuves.dossier:./donnees/preuves}") String dossier) {
        this.racine = Path.of(dossier).toAbsolutePath().normalize();
    }

    @Override
    public String ecrire(UUID commandeId, UUID preuveId, byte[] contenu) {
        String cle = commandeId + "/" + preuveId + ".bin";
        Path fichier = resoudre(cle);
        try {
            Files.createDirectories(fichier.getParent());
            Files.write(fichier, contenu, StandardOpenOption.CREATE_NEW);
        } catch (IOException e) {
            throw new UncheckedIOException("écriture de la preuve impossible : " + cle, e);
        }
        return cle;
    }

    @Override
    public byte[] lire(String cle) {
        try {
            return Files.readAllBytes(resoudre(cle));
        } catch (IOException e) {
            throw new UncheckedIOException("lecture de la preuve impossible : " + cle, e);
        }
    }

    private Path resoudre(String cle) {
        Path fichier = racine.resolve(cle).normalize();
        if (!fichier.startsWith(racine)) {
            throw new IllegalArgumentException("clé de stockage invalide");
        }
        return fichier;
    }
}
