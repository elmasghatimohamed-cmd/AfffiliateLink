package ma.affilatelink.profil.repositories;

import ma.affilatelink.profil.entities.Admin;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AdminRepository extends JpaRepository<Admin,Long> {
}
