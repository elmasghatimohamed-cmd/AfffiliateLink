package ma.affilatelink.security.config;


import com.nimbusds.jose.jwk.source.ImmutableSecret;
import jakarta.servlet.DispatcherType;
import ma.affilatelink.security.error.RestAccessDeniedHandler;
import ma.affilatelink.security.error.RestAuthenticationEntryPoint;
import ma.affilatelink.profil.api.ProfileApi;
import ma.affilatelink.security.token.AccessTokenTypeValidator;
import ma.affilatelink.security.token.AccountStateValidator;
import ma.affilatelink.security.token.ApiTokenIntrospector;
import ma.affilatelink.security.token.TokenClaims;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.oauth2.server.resource.authentication.OpaqueTokenAuthenticationProvider;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.authorization.AuthorityAuthorizationManager;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.authorization.AuthorizationManagers;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationProvider;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.time.Clock;
import java.util.Base64;

@Configuration
@EnableConfigurationProperties(JwtProperties.class)
public class SecurityConfig {

    private final SecretKey signingKey;

    public SecurityConfig(JwtProperties jwtProperties) {
        this.signingKey = new SecretKeySpec(
                Base64.getDecoder().decode(jwtProperties.secret()), "HmacSHA256");
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http,
                                            RestAuthenticationEntryPoint authenticationEntryPoint,
                                            RestAccessDeniedHandler accessDeniedHandler,
                                            JwtDecoder jwtDecoder,
                                            ApiTokenIntrospector apiTokenIntrospector) throws Exception {
        JwtAuthenticationProvider jwtProvider = new JwtAuthenticationProvider(jwtDecoder);
        jwtProvider.setJwtAuthenticationConverter(jwtAuthenticationConverter());
        AuthenticationManager jwtManager = new ProviderManager(jwtProvider);
        AuthenticationManager apiTokenManager =
                new ProviderManager(new OpaqueTokenAuthenticationProvider(apiTokenIntrospector));
        RequestMatcher postback = PathPatternRequestMatcher.withDefaults()
                .matcher(HttpMethod.POST, "/api/postbacks");

        http
                .csrf(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/advertisers").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/publishers").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/auth/login").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/auth/refresh").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/auth/logout").permitAll()
                        .requestMatchers(HttpMethod.GET, "/r/*").permitAll()
                        .requestMatchers(HttpMethod.GET,
                                "/actuator/health",
                                "/actuator/health/liveness",
                                "/actuator/health/readiness",
                                "/actuator/info").permitAll()
                        .requestMatchers("/actuator/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PATCH, "/api/admin/profiles/*/status").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/offers").hasRole("ADVERTISER")
                        .requestMatchers(HttpMethod.PUT, "/api/offers/*").hasRole("ADVERTISER")
                        .requestMatchers(HttpMethod.POST, "/api/offres/*/campaigns").hasRole("ADVERTISER")
                        .requestMatchers(HttpMethod.PATCH, "/api/campaigns/*/status").hasRole("ADVERTISER")
                        .requestMatchers(HttpMethod.POST, "/api/campaigns/*/participations").hasRole("PUBLISHER")
                        .requestMatchers(HttpMethod.POST, "/api/postbacks").hasAuthority(ApiTokenIntrospector.AUTHORITY)
                        .requestMatchers(HttpMethod.GET, "/api/advertisers/me/api-tokens").hasRole("ADVERTISER")
                        .requestMatchers(HttpMethod.POST, "/api/advertisers/me/api-tokens").hasRole("ADVERTISER")
                        .requestMatchers(HttpMethod.DELETE, "/api/advertisers/me/api-tokens/*").hasRole("ADVERTISER")
                        .requestMatchers(HttpMethod.GET, "/api/campaigns/*/budget").hasRole("ADVERTISER")
                        .requestMatchers(HttpMethod.PATCH, "/api/commissions/*").hasRole("ADVERTISER")
                        .requestMatchers(HttpMethod.GET, "/api/publishers/me/dashboard").hasRole("PUBLISHER")
                        .requestMatchers(HttpMethod.GET, "/api/advertisers/me/dashboard").hasRole("ADVERTISER")
                        .requestMatchers(HttpMethod.GET, "/api/campaigns/*/performance").hasRole("ADVERTISER")
                        .requestMatchers(HttpMethod.GET, "/api/publishers").hasAnyRole("ADVERTISER", "ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/publishers/{id}").access(staffOrPublisherSelf())
                        .requestMatchers(HttpMethod.GET, "/api/offers", "/api/offers/*", "/api/campaigns",
                                "/api/advertisers", "/api/advertisers/*").authenticated()
                        .anyRequest().denyAll())
                .exceptionHandling(e -> e
                        .authenticationEntryPoint(authenticationEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler))
                .oauth2ResourceServer(rs -> rs
                        .authenticationEntryPoint(authenticationEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler)
                        .authenticationManagerResolver(request ->
                                postback.matches(request) ? apiTokenManager : jwtManager));
        return http.build();
    }


    @Bean
    JwtDecoder jwtDecoder(ProfileApi profileApi) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(signingKey)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefault(),
                new AccessTokenTypeValidator(),
                new AccountStateValidator(profileApi)
        ));
        return decoder;
    }

    static AuthorizationManager<RequestAuthorizationContext> staffOrPublisherSelf() {
        AuthorizationManager<RequestAuthorizationContext> staff =
                AuthorityAuthorizationManager.hasAnyRole("ADVERTISER", "ADMIN");
        AuthorizationManager<RequestAuthorizationContext> publisherSelf = (authentication, context) -> {
            var caller = authentication.get();
            boolean allowed = caller != null
                    && caller.isAuthenticated()
                    && caller.getAuthorities().stream()
                            .anyMatch(authority -> "ROLE_PUBLISHER".equals(authority.getAuthority()))
                    && caller.getName().equals(context.getVariables().get("id"));
            return new AuthorizationDecision(allowed);
        };
        return AuthorizationManagers.anyOf(staff, publisherSelf);
    }

    @Bean
    JwtEncoder jwtEncoder() {
        return new NimbusJwtEncoder(new ImmutableSecret<>(signingKey));
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    private JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtGrantedAuthoritiesConverter authorities = new JwtGrantedAuthoritiesConverter();
        authorities.setAuthoritiesClaimName(TokenClaims.ROLE);
        authorities.setAuthorityPrefix("ROLE_");
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(authorities);
        return converter;
    }

    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }
}
