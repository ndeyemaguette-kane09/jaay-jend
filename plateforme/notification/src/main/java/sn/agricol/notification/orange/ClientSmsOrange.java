package sn.agricol.notification.orange;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * API SMS d'Orange Developer : jeton OAuth client_credentials valable une heure, envoi en
 * outboundSMSMessageRequest. Le jeton est renouvelé une minute avant son expiration, ou dès un refus 401.
 */
public class ClientSmsOrange {

    private static final Duration DELAI = Duration.ofSeconds(15);
    private static final Duration MARGE_JETON = Duration.ofMinutes(1);
    private static final URI JETON = URI.create("https://api.orange.com/oauth/v3/token");
    private static final String BASE_ENVOI = "https://api.orange.com/smsmessaging/v1/outbound/";

    private final HttpClient http;
    private final ObjectMapper convertisseur;
    private final String autorisationClient;
    private final String expediteur;
    private final String nomExpediteur;
    private final URI envoi;
    private final Clock horloge;

    private String jeton;
    private Instant jetonExpireLe = Instant.EPOCH;

    public ClientSmsOrange(String identifiantClient, String secretClient, String numeroExpediteur, String nomExpediteur,
                           ObjectMapper convertisseur, Clock horloge) {
        this.autorisationClient = "Basic " + java.util.Base64.getEncoder().encodeToString(
                (identifiantClient + ":" + secretClient).getBytes(StandardCharsets.UTF_8));
        this.expediteur = "tel:+" + numeroExpediteur.replaceAll("[^0-9]", "");
        this.nomExpediteur = nomExpediteur == null || nomExpediteur.isBlank() ? null : nomExpediteur.strip();
        this.envoi = URI.create(BASE_ENVOI + URLEncoder.encode(expediteur, StandardCharsets.UTF_8) + "/requests");
        this.convertisseur = convertisseur;
        this.horloge = horloge;
        this.http = HttpClient.newBuilder().connectTimeout(DELAI).build();
    }

    public URI adresseEnvoi() { return envoi; }

    public String corpsEnvoi(String numero, String texte) {
        Map<String, Object> demande = new LinkedHashMap<>();
        demande.put("address", "tel:+" + numero.replaceAll("[^0-9]", ""));
        demande.put("senderAddress", expediteur);
        if (nomExpediteur != null) {
            demande.put("senderName", nomExpediteur);
        }
        demande.put("outboundSMSTextMessage", Map.of("message", texte));
        try {
            return convertisseur.writeValueAsString(Map.of("outboundSMSMessageRequest", demande));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("SMS non sérialisable", e);
        }
    }

    public synchronized void envoyer(String numero, String texte) {
        HttpResponse<String> reponse = poster(numero, texte, jetonValide());
        if (reponse.statusCode() == 401) {
            jetonExpireLe = Instant.EPOCH;
            reponse = poster(numero, texte, jetonValide());
        }
        if (reponse.statusCode() / 100 != 2) {
            throw new IllegalStateException("Orange a refusé le SMS : HTTP " + reponse.statusCode() + " "
                    + reponse.body());
        }
    }

    boolean jetonAValider(Instant maintenant) {
        return jeton == null || !maintenant.isBefore(jetonExpireLe.minus(MARGE_JETON));
    }

    private String jetonValide() {
        Instant maintenant = horloge.instant();
        if (!jetonAValider(maintenant)) {
            return jeton;
        }
        HttpRequest requete = HttpRequest.newBuilder(JETON)
                .timeout(DELAI)
                .header("Authorization", autorisationClient)
                .header("Content-Type", "application/x-www-form-urlencoded")
                .header("Accept", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString("grant_type=client_credentials"))
                .build();
        HttpResponse<String> reponse = executer(requete);
        if (reponse.statusCode() / 100 != 2) {
            throw new IllegalStateException("jeton Orange refusé : HTTP " + reponse.statusCode());
        }
        try {
            JsonNode corps = convertisseur.readTree(reponse.body());
            jeton = corps.path("access_token").asText();
            jetonExpireLe = maintenant.plusSeconds(corps.path("expires_in").asInt());
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("réponse de jeton Orange illisible", e);
        }
        return jeton;
    }

    private HttpResponse<String> poster(String numero, String texte, String jetonAcces) {
        HttpRequest requete = HttpRequest.newBuilder(envoi)
                .timeout(DELAI)
                .header("Authorization", "Bearer " + jetonAcces)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(corpsEnvoi(numero, texte), StandardCharsets.UTF_8))
                .build();
        return executer(requete);
    }

    private HttpResponse<String> executer(HttpRequest requete) {
        try {
            return http.send(requete, HttpResponse.BodyHandlers.ofString());
        } catch (IOException e) {
            throw new IllegalStateException("API Orange injoignable", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("envoi interrompu", e);
        }
    }
}
