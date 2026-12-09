package ma.affilatelink.affiliate.repositories;

import ma.affilatelink.affiliate.entities.Click;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.UUID;

public interface ClickRepository extends JpaRepository<Click, UUID> {

    boolean existsByParticipation_IdAndIpHashAndBillableTrueAndCreatedAtAfter(
            Long participationId, String ipHash, LocalDateTime since);
}
