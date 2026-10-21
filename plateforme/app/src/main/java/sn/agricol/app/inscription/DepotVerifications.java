package sn.agricol.app.inscription;

import org.springframework.data.jpa.repository.JpaRepository;

public interface DepotVerifications extends JpaRepository<VerificationNumero, String> {
}
