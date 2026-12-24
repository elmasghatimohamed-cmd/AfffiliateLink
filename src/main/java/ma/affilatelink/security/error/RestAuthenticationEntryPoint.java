package ma.affilatelink.security.error;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.jwt.JwtValidationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Slf4j
@Component
@RequiredArgsConstructor
public class RestAuthenticationEntryPoint implements AuthenticationEntryPoint {

    private final SecurityErrorWriter writer;

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
                         AuthenticationException exception) throws IOException {
        String message;
        String challenge;
        if (exception instanceof InsufficientAuthenticationException) {
            message = SecurityErrorMessages.AUTHENTICATION_REQUIRED;
            challenge = "Bearer";
        } else {
            message = isExpired(exception)
                    ? SecurityErrorMessages.ACCESS_TOKEN_EXPIRED
                    : SecurityErrorMessages.INVALID_ACCESS_TOKEN;
            challenge = "Bearer error=\"invalid_token\"";
        }

        log.info("Request rejected with 401: {} ({} {})", message, request.getMethod(), request.getRequestURI());
        response.setHeader(HttpHeaders.WWW_AUTHENTICATE, challenge);
        writer.write(request, response, HttpStatus.UNAUTHORIZED, message);
    }

    private static boolean isExpired(Throwable exception) {
        for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
            if (cause instanceof JwtValidationException validation) {
                return validation.getErrors().stream()
                        .map(OAuth2Error::getDescription)
                        .anyMatch(description -> description != null && description.contains("expired"));
            }
        }
        return false;
    }
}
