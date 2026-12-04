package ma.affilatelink.security.config;

import ma.affilatelink.offer.services.CampaignService;
import ma.affilatelink.offer.services.EmailService;
import ma.affilatelink.offer.services.OfferService;
import ma.affilatelink.profil.api.ProfileCredentials;
import ma.affilatelink.profil.api.Role;
import ma.affilatelink.profil.services.AdminService;
import ma.affilatelink.profil.services.AdvertiserService;
import ma.affilatelink.profil.services.PublisherService;
import ma.affilatelink.security.token.AccessTokenService;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.client.RestClient;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;


@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"MAIL_HOST=localhost", "MAIL_USERNAME=test", "MAIL_PASSWORD=test"}
)
@Testcontainers
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class AuthorizationMatrixTest {

    @Container
    static final PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:16-alpine");

    @DynamicPropertySource
    static void configureDatabase(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Value("${local.server.port}")
    private int port;

    @Autowired
    private AccessTokenService accessTokenService;

    @MockitoBean private OfferService offerService;
    @MockitoBean private CampaignService campaignService;
    @MockitoBean private AdminService adminService;
    @MockitoBean private AdvertiserService advertiserService;
    @MockitoBean private PublisherService publisherService;
    @MockitoBean private EmailService emailService;

    static Stream<Arguments> roleRules() {
        return Stream.of(
                // méthode, route, rôle, autorisé ?
                Arguments.of("PATCH", "/api/admin/profiles/1/status", "ADMIN", true),
                Arguments.of("PATCH", "/api/admin/profiles/1/status", "ADVERTISER", false),
                Arguments.of("PATCH", "/api/admin/profiles/1/status", "PUBLISHER", false),

                Arguments.of("POST", "/api/offers", "ADVERTISER", true),
                Arguments.of("POST", "/api/offers", "PUBLISHER", false),
                Arguments.of("POST", "/api/offers", "ADMIN", false),
                Arguments.of("PUT", "/api/offers/1", "ADVERTISER", true),
                Arguments.of("PUT", "/api/offers/1", "PUBLISHER", false),
                Arguments.of("PUT", "/api/offers/1", "ADMIN", false),

                Arguments.of("POST", "/api/offres/1/campaigns", "ADVERTISER", true),
                Arguments.of("POST", "/api/offres/1/campaigns", "PUBLISHER", false),
                Arguments.of("POST", "/api/offres/1/campaigns", "ADMIN", false),
                Arguments.of("PATCH", "/api/campaigns/1/status", "ADVERTISER", true),
                Arguments.of("PATCH", "/api/campaigns/1/status", "PUBLISHER", false),
                Arguments.of("PATCH", "/api/campaigns/1/status", "ADMIN", false),

                Arguments.of("GET", "/api/publishers", "ADVERTISER", true),
                Arguments.of("GET", "/api/publishers", "ADMIN", true),
                Arguments.of("GET", "/api/publishers", "PUBLISHER", false),
                Arguments.of("GET", "/api/publishers/1", "PUBLISHER", false),

                Arguments.of("GET", "/api/offers", "PUBLISHER", true),
                Arguments.of("GET", "/api/offers/1", "PUBLISHER", true),
                Arguments.of("GET", "/api/campaigns", "PUBLISHER", true),
                Arguments.of("GET", "/api/advertisers", "PUBLISHER", true),
                Arguments.of("GET", "/api/advertisers/1", "ADVERTISER", true),

                // refus par défaut : route ou méthode non listée
                Arguments.of("GET", "/api/unknown", "ADMIN", false),
                Arguments.of("DELETE", "/api/offers/1", "ADVERTISER", false)
        );
    }

    @ParameterizedTest(name = "{2} {0} {1} -> autorisé = {3}")
    @MethodSource("roleRules")
    void eachRoleReachesOnlyItsRoutes(String method, String url, String role, boolean allowed) {
        int status = call(method, url, tokenFor(Role.valueOf(role)));

        if (allowed) {
            assertThat(status).isNotIn(401, 403);
        } else {
            assertThat(status).isEqualTo(403);
        }
    }

    static Stream<Arguments> protectedRoutes() {
        return Stream.of(
                Arguments.of("PATCH", "/api/admin/profiles/1/status"),
                Arguments.of("POST", "/api/offers"),
                Arguments.of("PUT", "/api/offers/1"),
                Arguments.of("POST", "/api/offres/1/campaigns"),
                Arguments.of("PATCH", "/api/campaigns/1/status"),
                Arguments.of("GET", "/api/offers"),
                Arguments.of("GET", "/api/campaigns"),
                Arguments.of("GET", "/api/advertisers"),
                Arguments.of("GET", "/api/publishers")
        );
    }

    @ParameterizedTest(name = "sans token : {0} {1} -> 401")
    @MethodSource("protectedRoutes")
    void protectedRoutesRequireAToken(String method, String url) {
        assertThat(call(method, url, null)).isEqualTo(401);
    }

    static Stream<Arguments> publicRoutes() {
        return Stream.of(
                Arguments.of("POST", "/api/advertisers"),
                Arguments.of("POST", "/api/publishers"),
                Arguments.of("POST", "/api/auth/login"),
                Arguments.of("POST", "/api/auth/refresh"),
                Arguments.of("POST", "/api/auth/logout")
        );
    }

    @ParameterizedTest(name = "route publique : {0} {1}")
    @MethodSource("publicRoutes")
    void publicRoutesNeedNoToken(String method, String url) {
        assertThat(call(method, url, null)).isNotIn(401, 403);
    }

    private int call(String method, String url, String token) {
        RestClient client = RestClient.builder()
                .baseUrl("http://localhost:" + port)
                .requestFactory(new JdkClientHttpRequestFactory())
                .build();

        RestClient.RequestBodySpec request = client.method(HttpMethod.valueOf(method)).uri(url);
        if (token != null) {
            request.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
        }
        if (!"GET".equals(method)) {
            request.contentType(MediaType.APPLICATION_JSON).body("{}");
        }
        return request.exchange((req, response) -> response.getStatusCode().value());
    }

    private String tokenFor(Role role) {
        ProfileCredentials account = new ProfileCredentials(1L, "matrix@test.local", "unused", role, true, 0);
        return accessTokenService.issue(account).value();
    }
}
