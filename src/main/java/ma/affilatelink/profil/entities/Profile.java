package ma.affilatelink.profil.entities;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;


import ma.affilatelink.profil.api.Role;
import ma.affilatelink.common.exceptions.InvalidProfileStatusException;
import ma.affilatelink.profil.enums.ProfileStatus;


@Entity
@Getter
@NoArgsConstructor
@Table(name = "profile")
@Inheritance(strategy = InheritanceType.JOINED)
public abstract class Profile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "email",unique = true,nullable = false)
    private String email;

    @Enumerated(EnumType.STRING)
    @Column(name = "status",nullable = false)
    private ProfileStatus status =  ProfileStatus.PENDING;

    @Column(name = "created_at",nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, length = 20)
    private Role role;

    @Column(name = "token_version", nullable = false)
    private int tokenVersion = 0;

    protected Profile(String email, String passwordHash, Role role) {
        this.email = email;
        this.passwordHash = passwordHash;
        this.role = role;
    }




    public void activate() {
        if (status != ProfileStatus.PENDING
                && status != ProfileStatus.SUSPENDED) {
            throw new InvalidProfileStatusException(
                    "Cannot activate a profile with status: " + status
            );
        }

        this.status = ProfileStatus.ACTIVE;
    }

    public void suspend() {
        if (status != ProfileStatus.ACTIVE) {
            throw new InvalidProfileStatusException(
                    "Cannot suspend a profile with status: " + status
            );
        }

        this.status = ProfileStatus.SUSPENDED;
        this.tokenVersion++;
    }

    public boolean isActive() {
        return status == ProfileStatus.ACTIVE;
    }


}
