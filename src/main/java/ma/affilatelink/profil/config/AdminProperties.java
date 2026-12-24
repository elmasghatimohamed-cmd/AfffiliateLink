package ma.affilatelink.profil.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.admin")
public record AdminProperties(String email, String password) {
    public AdminProperties {
        if (email == null || email.isBlank()) {
            throw new IllegalStateException("app.admin.email must be provided");
        }
        if (password == null || password.length() < 8 || password.length() > 16) {
            throw new IllegalStateException("app.admin.password must be between 8 and 16 characters");
        }
    }
}