package ma.affilatelink.security.token.apitoken;

import java.time.Duration;
import java.time.Instant;

public enum ApiTokenLifetime {
    ONE_DAY(Duration.ofDays(1)),
    SEVEN_DAYS(Duration.ofDays(7)),
    THIRTY_DAYS(Duration.ofDays(30)),
    ONE_YEAR(Duration.ofDays(365)),
    NEVER(null);

    private final Duration duration;

    ApiTokenLifetime(Duration duration) {
        this.duration = duration;
    }

    public Instant expiresAt(Instant now) {
        return duration == null ? null : now.plus(duration);
    }
}
