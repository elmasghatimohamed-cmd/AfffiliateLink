package ma.affilatelink.affiliate.controllers;

import lombok.RequiredArgsConstructor;
import ma.affilatelink.affiliate.dto.response.ParticipationResponse;
import ma.affilatelink.affiliate.services.ParticipationService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
class ParticipationController {

    private final ParticipationService participationService;

    @PostMapping("/api/campaigns/{id}/participations")
    public ResponseEntity<ParticipationResponse> join(@PathVariable("id") Long campaignId) {
        Long publisherId = Long.valueOf(
                SecurityContextHolder.getContext().getAuthentication().getName());

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(participationService.join(publisherId, campaignId));
    }
}
