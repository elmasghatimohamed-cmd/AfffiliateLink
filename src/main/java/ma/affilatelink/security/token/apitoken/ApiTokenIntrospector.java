package ma.affilatelink.security.token.apitoken;

import ma.affilatelink.security.token.SecureTokens;

import lombok.RequiredArgsConstructor;
import ma.affilatelink.profil.api.ProfileApi;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.DefaultOAuth2AuthenticatedPrincipal;
import org.springframework.security.oauth2.core.OAuth2AuthenticatedPrincipal;
import org.springframework.security.oauth2.server.resource.introspection.BadOpaqueTokenException;
import org.springframework.security.oauth2.server.resource.introspection.OpaqueTokenIntrospector;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.util.List;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class ApiTokenIntrospector implements OpaqueTokenIntrospector {

    public static final String AUTHORITY = "API_POSTBACK";

    private final ApiTokenRepository repository;
    private final ProfileApi profileApi;
    private final Clock clock;

    @Override
    public OAuth2AuthenticatedPrincipal introspect(String rawToken) {
        ApiToken token = repository.findByTokenHash(SecureTokens.hash(rawToken))
                .filter(t -> t.isActive(clock.instant()))
                .filter(t -> profileApi.isAdvertiserActive(t.getAdvertiserId()))
                .orElseThrow(() -> new BadOpaqueTokenException("Invalid API token"));

        String advertiserId = token.getAdvertiserId().toString();
        return new DefaultOAuth2AuthenticatedPrincipal(advertiserId,
                Map.of("sub", advertiserId),
                List.of(new SimpleGrantedAuthority(AUTHORITY)));
    }
}
