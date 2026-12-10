package ma.affilatelink.affiliate.repositories;

import ma.affilatelink.affiliate.entities.Commission;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CommissionRepository extends JpaRepository<Commission, Long> {
}
