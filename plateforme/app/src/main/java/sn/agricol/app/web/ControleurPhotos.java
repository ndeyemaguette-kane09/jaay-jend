package sn.agricol.app.web;

import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import sn.agricol.acteurs.ServiceActeurs;
import sn.agricol.app.photos.StockagePhotos;
import sn.agricol.marche.ServiceMarche;

@Controller
public class ControleurPhotos {

    private final ServiceMarche serviceMarche;
    private final ServiceActeurs serviceActeurs;
    private final StockagePhotos stockage;

    public ControleurPhotos(ServiceMarche serviceMarche, ServiceActeurs serviceActeurs, StockagePhotos stockage) {
        this.serviceMarche = serviceMarche;
        this.serviceActeurs = serviceActeurs;
        this.stockage = stockage;
    }

    @GetMapping("/photos/offres/{id}")
    public ResponseEntity<byte[]> photoOffre(@PathVariable("id") UUID id) {
        return servir(serviceMarche.offre(id).photo());
    }

    @GetMapping("/photos/acteurs/{id}")
    public ResponseEntity<byte[]> portrait(@PathVariable("id") UUID id) {
        return servir(serviceActeurs.parId(id).photo());
    }

    private ResponseEntity<byte[]> servir(String cle) {
        if (cle == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(stockage.typeDe(cle)))
                .cacheControl(CacheControl.maxAge(1, TimeUnit.DAYS).cachePrivate())
                .body(stockage.lire(cle));
    }
}
