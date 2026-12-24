package ma.affilatelink.affiliate.controllers;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import ma.affilatelink.affiliate.dto.request.PostbackRequest;
import ma.affilatelink.affiliate.dto.response.ConversionResponse;
import ma.affilatelink.affiliate.dto.response.PostbackResult;
import ma.affilatelink.affiliate.services.PostbackService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
class PostbackController {

    private final PostbackService postbackService;

    @PostMapping("/api/postbacks")
    public ResponseEntity<ConversionResponse> postback(@Valid @RequestBody PostbackRequest request) {
        Long advertiserId = Long.valueOf(
                SecurityContextHolder.getContext().getAuthentication().getName());

        PostbackResult result = postbackService.register(advertiserId, request);
        HttpStatus status = result.created() ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).body(result.conversion());
    }
}
