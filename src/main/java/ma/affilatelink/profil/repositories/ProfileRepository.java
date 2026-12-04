package ma.affilatelink.profil.repositories;

import ma.affilatelink.profil.entities.Profile;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ProfileRepository extends JpaRepository<Profile, Long> {

    boolean existsByEmail(String email);

    boolean existsByEmailIgnoreCase(String email);

    Optional<Profile> findByEmailIgnoreCase(String email);
}
