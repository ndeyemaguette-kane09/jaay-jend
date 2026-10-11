package sn.agricol.acteurs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ProfilTransporteurTest {

    @Test
    @DisplayName("un nouveau profil est disponible et vide")
    void commenceDisponible() {
        ProfilTransporteur profil = new ProfilTransporteur(UUID.randomUUID());

        assertTrue(profil.disponible());
        assertEquals("", profil.vehicule());
        assertTrue(profil.zonesListe().isEmpty());
        assertEquals("", profil.resume());
    }

    @Test
    @DisplayName("le résumé donne le véhicule et la capacité pour l'administration")
    void resumeLeVehicule() {
        ProfilTransporteur profil = new ProfilTransporteur(UUID.randomUUID());

        profil.mettreAJour("  Camion  ", 3000, List.of("Dakar", "Thiès"), true);

        assertEquals("Camion, 3000 kg", profil.resume());
        assertEquals(List.of("Dakar", "Thiès"), profil.zonesListe());
    }

    @Test
    void laCapaciteSeulePeutEtreRenseignee() {
        ProfilTransporteur profil = new ProfilTransporteur(UUID.randomUUID());

        profil.mettreAJour(null, 500, List.of(), true);

        assertEquals("500 kg", profil.resume());
    }

    @Test
    void indisponibleLeResteJusquaNouvelOrdre() {
        ProfilTransporteur profil = new ProfilTransporteur(UUID.randomUUID());

        profil.mettreAJour("Charrette", null, List.of(), false);

        assertFalse(profil.disponible());
    }
}
