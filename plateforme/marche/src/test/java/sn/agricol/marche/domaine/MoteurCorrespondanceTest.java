package sn.agricol.marche.domaine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import sn.agricol.shared.Fcfa;
import sn.agricol.shared.Filiere;
import sn.agricol.shared.Kilogrammes;
import sn.agricol.shared.Qualite;

class MoteurCorrespondanceTest {

    private static final Lieu THIAROYE = new Lieu("Marché Thiaroye", 14.7500, -17.3500);
    private static final Lieu SANGALKAM = new Lieu("Sangalkam", 14.7800, -17.2200);
    private static final Lieu POTOU = new Lieu("Potou", 15.6300, -16.5300);

    private static final LocalDate DEBUT = LocalDate.of(2026, 9, 1);
    private static final LocalDate FIN = LocalDate.of(2026, 9, 15);

    private final MoteurCorrespondance moteur = new MoteurCorrespondance();

    record Besoin(Filiere filiere, Kilogrammes quantite, Qualite qualiteMinimale, Fcfa prixCibleParKg,
                  LocalDate debutFenetre, LocalDate finFenetre, Lieu lieuLivraison, int rayonMaximalKm)
            implements CritereBesoin {}

    record Offre(String reference, Filiere filiere, Kilogrammes quantiteDisponible, Qualite qualite,
                 Fcfa prixDemandeParKg, LocalDate disponibleLe, Lieu lieuEnlevement, int indiceFiabilite)
            implements PropositionOffre {}

    private Besoin besoinStandard() {
        return new Besoin(Filiere.OIGNON, Kilogrammes.de(3000), Qualite.B, Fcfa.de(175),
                DEBUT, FIN, THIAROYE, 200);
    }

    private Offre offre(String reference, Filiere filiere, long kg, Qualite qualite, long prix,
                        LocalDate disponibleLe, Lieu lieu, int fiabilite) {
        return new Offre(reference, filiere, Kilogrammes.de(kg), qualite, Fcfa.de(prix),
                disponibleLe, lieu, fiabilite);
    }

    @Test
    @DisplayName("une offre d'une autre filière est écartée avec son motif")
    void ecarteLesAutresFilieres() {
        Correspondance c = moteur.evaluer(besoinStandard(),
                offre("OF-1", Filiere.TOMATE, 3000, Qualite.A, 100, DEBUT, THIAROYE, 90));

        assertFalse(c.retenue());
        assertEquals(Rejet.FILIERE_DIFFERENTE, c.rejet());
    }

    @Test
    void ecarteUneQualiteInsuffisante() {
        Correspondance c = moteur.evaluer(besoinStandard(),
                offre("OF-2", Filiere.OIGNON, 3000, Qualite.C, 100, DEBUT, THIAROYE, 90));

        assertEquals(Rejet.QUALITE_INSUFFISANTE, c.rejet());
    }

    @Test
    void ecarteUneDisponibiliteHorsFenetre() {
        Correspondance c = moteur.evaluer(besoinStandard(),
                offre("OF-3", Filiere.OIGNON, 3000, Qualite.A, 100, FIN.plusDays(3), THIAROYE, 90));

        assertEquals(Rejet.HORS_FENETRE, c.rejet());
    }

    @Test
    void ecarteUneOffreAuDelaDuRayon() {
        Besoin rayonCourt = new Besoin(Filiere.OIGNON, Kilogrammes.de(3000), Qualite.B, Fcfa.de(175),
                DEBUT, FIN, THIAROYE, 30);
        Correspondance c = moteur.evaluer(rayonCourt,
                offre("OF-4", Filiere.OIGNON, 3000, Qualite.A, 100, DEBUT, POTOU, 90));

        assertEquals(Rejet.TROP_LOIN, c.rejet());
    }

    @Test
    @DisplayName("une offre couvrant moins de 10 % du besoin ne vaut pas la peine d'être proposée")
    void ecarteLesQuantitesNegligeables() {
        Correspondance c = moteur.evaluer(besoinStandard(),
                offre("OF-5", Filiere.OIGNON, 100, Qualite.A, 100, DEBUT, THIAROYE, 90));

        assertEquals(Rejet.QUANTITE_NEGLIGEABLE, c.rejet());
    }

    @Test
    @DisplayName("l'offre proche et moins chère passe devant l'offre lointaine et chère")
    void classeParPertinence() {
        Offre proche = offre("OF-PROCHE", Filiere.OIGNON, 3000, Qualite.A, 160, DEBUT, SANGALKAM, 90);
        Offre lointaine = offre("OF-LOIN", Filiere.OIGNON, 3000, Qualite.B, 215, DEBUT.plusDays(7), POTOU, 50);

        List<Correspondance> classement = moteur.classer(besoinStandard(), List.of(lointaine, proche));

        assertEquals("OF-PROCHE", classement.get(0).referenceOffre());
        assertTrue(classement.get(0).score() > classement.get(1).score());
    }

    @Test
    void leScoreResteDansLIntervalleAffiche() {
        Correspondance c = moteur.evaluer(besoinStandard(),
                offre("OF-6", Filiere.OIGNON, 3000, Qualite.A, 160, DEBUT, SANGALKAM, 90));

        assertTrue(c.score() >= 0 && c.score() <= 100);
        assertTrue(c.retenue());
        assertFalse(c.raisons().isEmpty());
    }

    @Test
    @DisplayName("la quantité retenue ne dépasse ni le besoin ni l'offre")
    void plafonneLaQuantiteRetenue() {
        Correspondance couvrante = moteur.evaluer(besoinStandard(),
                offre("OF-7", Filiere.OIGNON, 9000, Qualite.A, 160, DEBUT, SANGALKAM, 90));
        Correspondance partielle = moteur.evaluer(besoinStandard(),
                offre("OF-8", Filiere.OIGNON, 1200, Qualite.A, 160, DEBUT, SANGALKAM, 90));

        assertEquals(Kilogrammes.de(3000), couvrante.quantiteRetenue());
        assertEquals(Kilogrammes.de(1200), partielle.quantiteRetenue());
    }

    @Test
    void lEcartDePrixEstNegatifQuandLOffreEstMoinsChere() {
        Correspondance c = moteur.evaluer(besoinStandard(),
                offre("OF-9", Filiere.OIGNON, 3000, Qualite.A, 160, DEBUT, SANGALKAM, 90));

        assertTrue(c.ecartPrixPourcent().signum() < 0);
    }

    @Test
    @DisplayName("les offres écartées restent dans le classement pour rester traçables")
    void conserveLesRejetsDansLeClassement() {
        List<Correspondance> classement = moteur.classer(besoinStandard(), List.of(
                offre("OF-A", Filiere.OIGNON, 3000, Qualite.A, 160, DEBUT, SANGALKAM, 90),
                offre("OF-B", Filiere.TOMATE, 3000, Qualite.A, 160, DEBUT, SANGALKAM, 90)));

        assertEquals(2, classement.size());
    }
}
