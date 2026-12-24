package ma.affilatelink.security.token.apitoken;

import ma.affilatelink.security.token.apitoken.dto.ApiTokenResponse;
import ma.affilatelink.security.token.apitoken.dto.CreateApiTokenRequest;
import ma.affilatelink.security.token.apitoken.dto.CreatedApiTokenResponse;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/advertisers/me/api-tokens")
@RequiredArgsConstructor
class ApiTokenController {

    private final ApiTokenService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CreatedApiTokenResponse create(@Valid @RequestBody CreateApiTokenRequest request,
                                          Authentication authentication) {
        return service.create(Long.valueOf(authentication.getName()), request);
    }

    @GetMapping
    public List<ApiTokenResponse> list(Authentication authentication) {
        return service.list(Long.valueOf(authentication.getName()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void revoke(@PathVariable("id") Long id, Authentication authentication) {
        service.revoke(Long.valueOf(authentication.getName()), id);
    }
}
