package sn.agricol.notification;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

public record MessageSms(Instant le, String numero, boolean entrant, String texte) {

    private static final DateTimeFormatter HEURE = DateTimeFormatter.ofPattern("HH:mm")
            .withZone(ZoneId.of("Africa/Dakar"));

    public String heure() { return HEURE.format(le); }
}
