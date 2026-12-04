package ma.affilatelink.profil.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.affilatelink.profil.entities.Admin;
import ma.affilatelink.profil.entities.Profile;
import ma.affilatelink.profil.repositories.AdminRepository;
import ma.affilatelink.profil.repositories.ProfileRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.Optional;

@Slf4j
@Component
@RequiredArgsConstructor
@EnableConfigurationProperties(AdminProperties.class)
public class AdminAccountInitializer implements ApplicationRunner {

    private final AdminProperties properties;
    private final ProfileRepository profileRepository;
    private final AdminRepository adminRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        String email = properties.email().trim().toLowerCase(Locale.ROOT);
        Optional<Profile> existing = profileRepository.findByEmailIgnoreCase(email);

        if (existing.isPresent()) {
            if (existing.get() instanceof Admin) {
                log.info("Initial administrator already provisioned (id={})", existing.get().getId());
                return;
            }
            throw new IllegalStateException("The configured administrator e-mail is already used by another profile");
        }

        Admin admin = adminRepository.save(new Admin(email, passwordEncoder.encode(properties.password())));
        log.info("Initial administrator provisioned (id={})", admin.getId());
    }
}