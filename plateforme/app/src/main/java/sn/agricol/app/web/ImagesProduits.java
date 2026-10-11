package sn.agricol.app.web;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import sn.agricol.acteurs.Acteur;
import sn.agricol.marche.Offre;
import sn.agricol.shared.Filiere;

@Component("images")
public class ImagesProduits {

    private static final List<String> FORMATS_PHOTO = List.of("jpg", "jpeg", "webp", "png");

    private final Map<Filiere, String> parFiliere = new EnumMap<>(Filiere.class);

    public ImagesProduits() {
        for (Filiere filiere : Filiere.values()) {
            String nom = filiere.name().toLowerCase();
            String url = "/images/produits/" + nom + ".svg";
            for (String format : FORMATS_PHOTO) {
                if (new ClassPathResource("static/images/produits/" + nom + "." + format).exists()) {
                    url = "/images/produits/" + nom + "." + format;
                    break;
                }
            }
            parFiliere.put(filiere, url);
        }
    }

    public String produit(Filiere filiere) {
        return parFiliere.get(filiere);
    }

    public String offre(Offre offre) {
        return offre.photo() != null ? "/photos/offres/" + offre.id() : produit(offre.filiere());
    }

    public boolean photoReelle(Offre offre) {
        return offre.photo() != null;
    }

    public String acteur(Acteur acteur) {
        return acteur.photo() != null ? "/photos/acteurs/" + acteur.id() : null;
    }
}
