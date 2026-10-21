package sn.agricol.notification.orange;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ClientSmsOrangeTest {

    private final ClientSmsOrange client = new ClientSmsOrange("id", "secret", "2210000", "JaayJend",
            new ObjectMapper(), Clock.fixed(Instant.parse("2026-10-21T08:00:00Z"), ZoneOffset.UTC));

    @Test
    @DisplayName("l'adresse d'envoi porte le numéro expéditeur encodé, comme l'exige Orange")
    void adresseDEnvoi() {
        assertEquals("https://api.orange.com/smsmessaging/v1/outbound/tel%3A%2B2210000/requests",
                client.adresseEnvoi().toString());
    }

    @Test
    void sansJetonIlFautEnDemanderUn() {
        assertTrue(client.jetonAValider(Instant.parse("2026-10-21T08:00:00Z")));
    }

    @Test
    @DisplayName("le corps d'envoi suit le format outboundSMSMessageRequest avec le nom d'expéditeur")
    void corpsDEnvoi() {
        String corps = client.corpsEnvoi("+221 77 123 45 67", "Bonjour");
        assertTrue(corps.contains("\"address\":\"tel:+221771234567\""));
        assertTrue(corps.contains("\"senderAddress\":\"tel:+2210000\""));
        assertTrue(corps.contains("\"senderName\":\"JaayJend\""));
        assertTrue(corps.contains("\"message\":\"Bonjour\""));
        assertFalse(corps.contains("null"));
    }
}
