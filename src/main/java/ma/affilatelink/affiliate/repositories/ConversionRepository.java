package ma.affilatelink.affiliate.repositories;

import ma.affilatelink.affiliate.entities.Conversion;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ConversionRepository extends JpaRepository<Conversion, Long> {

    @EntityGraph(attributePaths = "click")
    Optional<Conversion> findByAdvertiserIdAndOrderId(Long advertiserId, String orderId);
}
