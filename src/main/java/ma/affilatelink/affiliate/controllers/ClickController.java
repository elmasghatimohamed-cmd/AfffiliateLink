package ma.affilatelink.affiliate.controllers;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import ma.affilatelink.affiliate.dto.response.ClickRedirect;
import ma.affilatelink.affiliate.services.ClickService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;

@RestController
@RequiredArgsConstructor
class ClickController {

    private final ClickService clickService;

    @GetMapping("/r/{code}")
    public ResponseEntity<Void> redirect(@PathVariable("code") String code,
                                         HttpServletRequest request) {
        ClickRedirect redirect = clickService.registerClick(code, request.getRemoteAddr());

        URI target = UriComponentsBuilder.fromUriString(redirect.destinationUrl())
                .queryParam("aff_click_id", redirect.clickId())
                .build().toUri();

        return ResponseEntity.status(HttpStatus.FOUND).location(target).build();
    }
}
