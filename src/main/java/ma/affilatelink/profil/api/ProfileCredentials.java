package ma.affilatelink.profil.api;

public record ProfileCredentials(
        Long id, String email, String passwordHash, Role role, boolean active, int tokenVersion) {

    @Override
    public String toString() {
        return "ProfileCredentials[id=" + id + ", role=" + role + ", active=" + active + "]";
    }
}