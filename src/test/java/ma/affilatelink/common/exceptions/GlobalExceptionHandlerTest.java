package ma.affilatelink.common.exceptions;

import jakarta.servlet.http.HttpServletRequest;
import ma.affilatelink.common.ApiResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;

import java.util.NoSuchElementException;

import static org.assertj.core.api.Assertions.assertThat;

class GlobalExceptionHandlerTest {

    private GlobalExceptionHandler handler;
    private HttpServletRequest request;

    @BeforeEach
    void setUp() {
        handler = new GlobalExceptionHandler();

        MockHttpServletRequest mockRequest =
                new MockHttpServletRequest();

        mockRequest.setRequestURI("/api/offers/99");
        request = mockRequest;
    }

    @Test
    void shouldReturn404WhenResourceIsNotFound() {
        ResponseEntity<ApiResponse> response =
                handler.handleNotFound(
                        new NoSuchElementException("Offer not found"),
                        request
                );

        assertThat(response.getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);

        assertThat(response.getBody().status()).isEqualTo(404);
        assertThat(response.getBody().message())
                .isEqualTo("Offer not found");
        assertThat(response.getBody().path())
                .isEqualTo("/api/offers/99");
    }

    @Test
    void shouldReturn409WhenBusinessConflictOccurs() {
        ResponseEntity<ApiResponse> response =
                handler.handleConflict(
                        new InvalidCampaignStatusException(
                                "Invalid campaign transition"
                        ),
                        request
                );

        assertThat(response.getStatusCode())
                .isEqualTo(HttpStatus.CONFLICT);

        assertThat(response.getBody().status()).isEqualTo(409);
    }

    @Test
    void shouldReturn400WhenRequestDataIsInvalid() {
        ResponseEntity<ApiResponse> response =
                handler.handleBadRequest(
                        new IllegalArgumentException("Invalid status"),
                        request
                );

        assertThat(response.getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);

        assertThat(response.getBody().status()).isEqualTo(400);
        assertThat(response.getBody().message())
                .isEqualTo("Invalid status");
    }

    @Test
    void shouldReturn500WithoutExposingInternalErrorDetails() {
        ResponseEntity<ApiResponse> response =
                handler.handleGeneral(
                        new RuntimeException("Database password leaked"),
                        request
                );

        assertThat(response.getStatusCode())
                .isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);

        assertThat(response.getBody().status()).isEqualTo(500);
        assertThat(response.getBody().message())
                .isEqualTo("An unexpected error occurred");
    }

    @Test
    void shouldReturnAllValidationErrorsInErrorsArray() throws Exception {
        BeanPropertyBindingResult bindingResult =
                new BeanPropertyBindingResult(new Object(), "request");
        bindingResult.addError(new FieldError("request", "website", "must be a valid URL"));
        bindingResult.addError(new FieldError("request", "email", "must be a valid email"));
        MethodParameter parameter = new MethodParameter(
                getClass().getDeclaredMethod("sampleEndpoint", String.class), 0);

        ResponseEntity<ApiResponse> response = handler.handleValidation(
                new MethodArgumentNotValidException(parameter, bindingResult), request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody().message()).isEqualTo("email: must be a valid email");
        assertThat(response.getBody().errors()).containsExactly(
                new ApiResponse.ApiError(400, "email", "must be a valid email"),
                new ApiResponse.ApiError(400, "website", "must be a valid URL"));
    }

    @Test
    void shouldReturnSingleElementErrorsArrayForNotFound() {
        ResponseEntity<ApiResponse> response =
                handler.handleNotFound(new NoSuchElementException("Offer not found"), request);

        assertThat(response.getBody().errors())
                .containsExactly(new ApiResponse.ApiError(404, null, "Offer not found"));
    }

    @Test
    void shouldNotAddErrorsArrayTo401And403() {
        ResponseEntity<ApiResponse> unauthorized =
                handler.handleUnauthorized(new InvalidCredentialsException(), request);
        ResponseEntity<ApiResponse> forbidden =
                handler.handleForbidden(new AccountNotActiveException(), request);

        assertThat(unauthorized.getBody().status()).isEqualTo(401);
        assertThat(unauthorized.getBody().errors()).isNull();
        assertThat(forbidden.getBody().status()).isEqualTo(403);
        assertThat(forbidden.getBody().errors()).isNull();
    }

    @Test
    void shouldReturn405WhenMethodIsNotSupported() {
        ResponseEntity<ApiResponse> response =
                handler.handleMethodNotSupported(
                        new HttpRequestMethodNotSupportedException("DELETE"),
                        request
                );

        assertThat(response.getStatusCode())
                .isEqualTo(HttpStatus.METHOD_NOT_ALLOWED);

        assertThat(response.getBody().status()).isEqualTo(405);
        assertThat(response.getBody().message())
                .isEqualTo("Method not allowed");
        assertThat(response.getBody().path())
                .isEqualTo("/api/offers/99");
    }

    @Test
    void shouldNotExposeEmailInConflictMessage() {
        EmailAlreadyExistsException exception =
                new EmailAlreadyExistsException("private@example.com");

        ResponseEntity<ApiResponse> response =
                handler.handleConflict(exception, request);

        assertThat(response.getBody().message())
                .doesNotContain("private@example.com");
    }


    void sampleEndpoint(String body) {
    }
}