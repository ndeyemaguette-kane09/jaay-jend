package sn.agricol.notification.android;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.List;
import java.util.Map;

public class ClientSmsGatewayAndroid {

    private static final Duration DELAI = Duration.ofSeconds(15);

    private final HttpClient http;
    private final URI envoi;
    private final String autorisation;
    private final ObjectMapper convertisseur;

    public ClientSmsGatewayAndroid(String urlBase, String utilisateur, String motDePasse, ObjectMapper convertisseur) {
        String base = urlBase.endsWith("/") ? urlBase.substring(0, urlBase.length() - 1) : urlBase;
        this.envoi = URI.create(base + "/3rdparty/v1/messages");
        this.autorisation = "Basic " + Base64.getEncoder()
                .encodeToString((utilisateur + ":" + motDePasse).getBytes(StandardCharsets.UTF_8));
        this.convertisseur = convertisseur;
        this.http = HttpClient.newBuilder().connectTimeout(DELAI).build();
    }

    public String corpsEnvoi(String numero, String texte) {
        try {
            return convertisseur.writeValueAsString(Map.of(
                    "textMessage", Map.of("text", texte),
                    "phoneNumbers", List.of(numero)));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("SMS non sérialisable", e);
        }
    }

    public void envoyer(String numero, String texte) {
        HttpRequest requete = HttpRequest.newBuilder(envoi)
                .timeout(DELAI)
                .header("Authorization", autorisation)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(corpsEnvoi(numero, texte), StandardCharsets.UTF_8))
                .build();
        try {
            HttpResponse<String> reponse = http.send(requete, HttpResponse.BodyHandlers.ofString());
            if (reponse.statusCode() / 100 != 2) {
                throw new IllegalStateException("le téléphone passerelle a refusé le SMS : HTTP "
                        + reponse.statusCode() + " " + reponse.body());
            }
        } catch (IOException e) {
            throw new IllegalStateException("téléphone passerelle injoignable à " + envoi, e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("envoi interrompu", e);
        }
    }
}
