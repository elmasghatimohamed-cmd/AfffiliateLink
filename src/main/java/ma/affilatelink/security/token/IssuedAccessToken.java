package ma.affilatelink.security.token;

public record IssuedAccessToken(String value, long expiresInSeconds) {
    @Override
    public String toString() {
        return "IssuedAccessToken[expiresIn=" + expiresInSeconds + "s]";
    }
}