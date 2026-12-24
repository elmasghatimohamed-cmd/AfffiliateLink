package ma.affilatelink.profil.entities;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import ma.affilatelink.common.exceptions.InvalidProfileStatusException;
import ma.affilatelink.profil.api.Role;

@Entity
@Table(name = "admin")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Admin extends Profile {

    public Admin(String email, String passwordHash) {
        super(email, passwordHash, Role.ADMIN);
        activate();
    }

    @Override
    public void suspend() {
        throw new InvalidProfileStatusException("An administrator cannot be suspended");
    }
}
