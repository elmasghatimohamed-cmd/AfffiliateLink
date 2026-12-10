package ma.affilatelink.affiliate.config;

import jakarta.validation.constraints.Min;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "affiliate.postback.rate-limit")
public record PostbackRateLimitProperties(
        @DefaultValue("5") @Min(1) int requestsPerMinute
) {
}
