package sn.agricol.app.securite;

import java.time.Instant;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sn.agricol.acteurs.Acteur;
import sn.agricol.acteurs.DepotActeurs;
import sn.agricol.acteurs.StatutCompte;
import sn.agricol.shared.NumeroTelephone;

@Service
public class ServiceDetailsActeur implements UserDetailsService {

    private final DepotActeurs depot;
    private final GardeConnexion garde;

    public ServiceDetailsActeur(DepotActeurs depot, GardeConnexion garde) {
        this.depot = depot;
        this.garde = garde;
    }

    @Override
    @Transactional(readOnly = true)
    public ActeurAuthentifie loadUserByUsername(String identifiant) {
        String normalise;
        try {
            normalise = NumeroTelephone.de(identifiant).format();
        } catch (IllegalArgumentException e) {
            throw new UsernameNotFoundException("identifiant invalide");
        }
        Acteur acteur = depot.findByTelephone(normalise)
                .orElseThrow(() -> new UsernameNotFoundException("compte inconnu"));
        if (!acteur.peutSeConnecter() || acteur.statutCompte() == StatutCompte.REFUSE) {
            throw new UsernameNotFoundException("ce compte n'a pas d'accès web");
        }
        return new ActeurAuthentifie(acteur, garde.estBloque(normalise, Instant.now()));
    }
}
