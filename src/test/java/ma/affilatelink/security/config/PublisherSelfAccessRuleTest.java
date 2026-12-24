package ma.affilatelink.security.config;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.authorization.AuthorizationResult;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class PublisherSelfAccessRuleTest {

    private final AuthorizationManager<RequestAuthorizationContext> rule = SecurityConfig.staffOrPublisherSelf();

    @Test
    void publisherReadsItsOwnProfile() {
        assertThat(granted(user("7", "ROLE_PUBLISHER"), "7")).isTrue();
    }

    @Test
    void publisherCannotReadAnotherPublisher() {
        assertThat(granted(user("7", "ROLE_PUBLISHER"), "8")).isFalse();
    }

    @Test
    void advertiserAndAdminReadAnyPublisher() {
        assertThat(granted(user("3", "ROLE_ADVERTISER"), "8")).isTrue();
        assertThat(granted(user("1", "ROLE_ADMIN"), "8")).isTrue();
    }

    @Test
    void anonymousCallerIsRefused() {
        Authentication anonymous = new AnonymousAuthenticationToken(
                "key", "anonymousUser", AuthorityUtils.createAuthorityList("ROLE_ANONYMOUS"));

        assertThat(granted(anonymous, "8")).isFalse();
    }

    private boolean granted(Authentication authentication, String id) {
        RequestAuthorizationContext context =
                new RequestAuthorizationContext(new MockHttpServletRequest("GET", "/api/publishers/" + id), Map.of("id", id));
        AuthorizationResult result = rule.authorize(() -> authentication, context);
        return result != null && result.isGranted();
    }

    private static Authentication user(String id, String role) {
        return new UsernamePasswordAuthenticationToken(id, null, AuthorityUtils.createAuthorityList(role));
    }
}
