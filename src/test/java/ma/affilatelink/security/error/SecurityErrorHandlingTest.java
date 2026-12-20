package ma.affilatelink.security.error;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.jwt.JwtValidationException;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class SecurityErrorHandlingTest {

    private final SecurityErrorWriter writer = new SecurityErrorWriter(JsonMapper.builder().build());
    private final RestAuthenticationEntryPoint entryPoint = new RestAuthenticationEntryPoint(writer);
    private final RestAccessDeniedHandler accessDeniedHandler = new RestAccessDeniedHandler(writer);

    private final MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/offers");
    private final MockHttpServletResponse response = new MockHttpServletResponse();

    @Test
    void missingTokenGives401AuthenticationRequired() throws Exception {
        entryPoint.commence(request, response,
                new InsufficientAuthenticationException("Full authentication is required"));

        assertThat(response.getHeader("WWW-Authenticate")).isEqualTo("Bearer");
        assertBody(401, "Unauthorized", "Authentication required");
    }

    @Test
    void expiredTokenGives401AccessTokenExpired() throws Exception {
        OAuth2Error expired = new OAuth2Error("invalid_token", "Jwt expired at 2026-12-03T10:00:00Z", null);
        JwtValidationException validation = new JwtValidationException("Unable to validate Jwt", List.of(expired));

        entryPoint.commence(request, response, new InvalidBearerTokenException(validation.getMessage(), validation));

        assertThat(response.getHeader("WWW-Authenticate")).isEqualTo("Bearer error=\"invalid_token\"");
        assertBody(401, "Unauthorized", "Access token expired");
    }

    @Test
    void tamperedTokenGives401WithoutTechnicalDetails() throws Exception {
        entryPoint.commence(request, response,
                new InvalidBearerTokenException("Signed JWT rejected: Invalid signature"));

        assertBody(401, "Unauthorized", "Invalid access token");
        assertThat(response.getContentAsString())
                .doesNotContain("Signed JWT rejected")
                .doesNotContain("Exception");
    }

    @Test
    void accessDeniedGives403() throws Exception {
        accessDeniedHandler.handle(request, response, new AccessDeniedException("Access Denied"));

        assertBody(403, "Forbidden", "Access denied");
    }

    private void assertBody(int status, String error, String message) throws Exception {
        String body = response.getContentAsString();
        assertThat(response.getStatus()).isEqualTo(status);
        assertThat(response.getContentType()).startsWith("application/json");
        assertThat((Integer) JsonPath.read(body, "$.status")).isEqualTo(status);
        assertThat((String) JsonPath.read(body, "$.error")).isEqualTo(error);
        assertThat((String) JsonPath.read(body, "$.message")).isEqualTo(message);
        assertThat((String) JsonPath.read(body, "$.path")).isEqualTo("/api/offers");
        assertThat((Object) JsonPath.read(body, "$.timestamp")).isNotNull();
        assertThat(body).doesNotContain("\"errors\"");
    }
}
