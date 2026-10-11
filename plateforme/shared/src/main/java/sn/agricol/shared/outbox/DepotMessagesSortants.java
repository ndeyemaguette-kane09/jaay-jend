package sn.agricol.shared.outbox;

import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DepotMessagesSortants extends JpaRepository<MessageSortant, UUID> {

    List<MessageSortant> findByPublieLeIsNullOrderBySurvenuLeAsc(Limit limite);
}
