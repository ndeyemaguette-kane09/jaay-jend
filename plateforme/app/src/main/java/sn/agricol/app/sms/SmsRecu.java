package sn.agricol.app.sms;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "sms_recu")
public class SmsRecu {

    @Id
    @Column(length = 64)
    private String id;

    @Column(name = "recu_le", nullable = false)
    private Instant recuLe;

    protected SmsRecu() {}

    public SmsRecu(String id, Instant recuLe) {
        this.id = id;
        this.recuLe = recuLe;
    }

    public String id() { return id; }
    public Instant recuLe() { return recuLe; }
}
