package sn.agricol.app.push;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import sn.agricol.notification.push.ServicePush;

@Component
public class DiffusionPush {

    private final ServicePush servicePush;

    public DiffusionPush(ServicePush servicePush) {
        this.servicePush = servicePush;
    }

    @Scheduled(fixedDelayString = "${agricol.push.intervalle-ms:15000}", initialDelay = 20_000)
    public void diffuser() {
        servicePush.diffuser();
    }
}
