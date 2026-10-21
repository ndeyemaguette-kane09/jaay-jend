package sn.agricol.notification.domaine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import sn.agricol.shared.Filiere;
import sn.agricol.shared.Kilogrammes;

class AnalyseurSmsEntrantTest {

    private final AnalyseurSmsEntrant analyseur = new AnalyseurSmsEntrant();

    @Test
    @DisplayName("OFFRE OIGNON 100 SAC50 9000 donne 5 tonnes à 180 F/kg")
    void analyseUneOffre() {
        CommandeSms commande = analyseur.analyser("OFFRE OIGNON 100 SAC50 9000");

        CommandeSms.DeclarerOffre offre = assertInstanceOf(CommandeSms.DeclarerOffre.class, commande);
        assertEquals(Filiere.OIGNON, offre.filiere());
        assertEquals(Kilogrammes.de(5000), offre.quantite());
        assertEquals(0, offre.prixParKg().compareTo(new BigDecimal("180.00")));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "offre oignon 100 sac50 9000",
            "  OFFRE   OIGNON   100   SAC50S   9000  ",
            "Offre Oignon 100 Sac25 5000"})
    @DisplayName("la casse, les espaces et le pluriel ne bloquent pas la lecture")
    void toleranteALaSaisie(String texte) {
        assertInstanceOf(CommandeSms.DeclarerOffre.class, analyseur.analyser(texte));
    }

    @Test
    void accepteLaVirguleDecimale() {
        CommandeSms.DeclarerOffre offre = assertInstanceOf(CommandeSms.DeclarerOffre.class,
                analyseur.analyser("OFFRE OIGNON 1,5 TONNE 175000"));
        assertEquals(Kilogrammes.de(1500), offre.quantite());
    }

    @Test
    void analyseUneReponse() {
        CommandeSms.Repondre oui = assertInstanceOf(CommandeSms.Repondre.class, analyseur.analyser("oui a42"));
        assertTrue(oui.accepte());
        assertEquals("A42", oui.codeProposition());

        CommandeSms.Repondre non = assertInstanceOf(CommandeSms.Repondre.class, analyseur.analyser("NON A42"));
        assertTrue(!non.accepte());
    }

    @Test
    void analyseLaConsultationDePrixEtLAide() {
        assertInstanceOf(CommandeSms.ConsulterPrix.class, analyseur.analyser("PRIX oignon"));
        assertInstanceOf(CommandeSms.DemanderAide.class, analyseur.analyser("aide"));
    }

    @Test
    @DisplayName("DEMANDES liste toutes les demandes, DEMANDES OIGNON seulement celles du produit")
    void analyseLaConsultationDesDemandes() {
        CommandeSms.ConsulterDemandes toutes = assertInstanceOf(CommandeSms.ConsulterDemandes.class,
                analyseur.analyser("demandes"));
        assertEquals(null, toutes.filiere());

        CommandeSms.ConsulterDemandes oignon = assertInstanceOf(CommandeSms.ConsulterDemandes.class,
                analyseur.analyser("DEMANDES oignon"));
        assertEquals(Filiere.OIGNON, oignon.filiere());

        CommandeSms.ConsulterDemandes suite = assertInstanceOf(CommandeSms.ConsulterDemandes.class,
                analyseur.analyser("DEMANDES oignon 2"));
        assertEquals(Filiere.OIGNON, suite.filiere());
        assertEquals(2, suite.page());
        assertEquals(1, toutes.page());
    }

    @Test
    @DisplayName("VENDRE D7K2 accepte la demande telle quelle, VENDRE D7K2 10 SAC50 10000 propose ses conditions")
    void analyseLaVenteSurDemande() {
        CommandeSms.VendreSurDemande telleQuelle = assertInstanceOf(CommandeSms.VendreSurDemande.class,
                analyseur.analyser("vendre d7k2"));
        assertEquals("D7K2", telleQuelle.codeDemande());
        assertTrue(telleQuelle.auxConditionsDeLAcheteur());

        CommandeSms.VendreSurDemande contre = assertInstanceOf(CommandeSms.VendreSurDemande.class,
                analyseur.analyser("VENDRE D7K2 10 SAC50 10000"));
        assertEquals(Kilogrammes.de(500), contre.quantite());
        assertEquals(0, new BigDecimal("200").compareTo(contre.prixParKg()));

        assertInstanceOf(CommandeSms.NonComprise.class, analyseur.analyser("VENDRE D7K2 10"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"bonjour", "OFFRE OIGNON 100", "OFFRE MANGUE 10 SAC50 5000", "   ", "OUI"})
    @DisplayName("un message hors format renvoie une incompréhension explicable, jamais une exception")
    void expliqueCeQuiNaPasEteCompris(String texte) {
        CommandeSms.NonComprise resultat =
                assertInstanceOf(CommandeSms.NonComprise.class, analyseur.analyser(texte));
        assertTrue(resultat.explication() != null && !resultat.explication().isBlank());
    }

    @ParameterizedTest
    @ValueSource(strings = {"OFFRE OIGNON 100 SAC 7000", "OFFRE TOMATE 20 CAISSES 6000", "VENDRE D7K2 10 CARTON 3000"})
    @DisplayName("un contenant sans poids est refusé avec la façon de l'écrire, jamais converti à un poids supposé")
    void refuseUnContenantSansPoids(String texte) {
        CommandeSms.NonComprise resultat =
                assertInstanceOf(CommandeSms.NonComprise.class, analyseur.analyser(texte));
        assertTrue(resultat.explication().contains("SAC50"));
    }
}
