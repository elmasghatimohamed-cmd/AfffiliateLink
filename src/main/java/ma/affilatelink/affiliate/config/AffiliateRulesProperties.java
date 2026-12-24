package ma.affilatelink.affiliate.config;

import jakarta.validation.constraints.NotNull;
import org.hibernate.validator.constraints.time.DurationMin;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

@Validated
@ConfigurationProperties(prefix = "affiliate.rules")
public record AffiliateRulesProperties(
        @DefaultValue("10m") @NotNull @DurationMin(nanos = 1) Duration billableClickWindow,
        @DefaultValue("30d") @NotNull @DurationMin(nanos = 1) Duration attributionWindow
) {
}
