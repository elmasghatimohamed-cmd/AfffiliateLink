package ma.affilatelink.profil.repositories;

import ma.affilatelink.profil.entities.Publisher;
import ma.affilatelink.profil.enums.ProfileStatus;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PublisherRepository extends JpaRepository<Publisher, Long> {
    boolean existsByIdAndStatus(Long id, ProfileStatus status);
}
