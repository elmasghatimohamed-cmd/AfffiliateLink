package ma.affilatelink.affiliate.dto.response;

import java.util.UUID;

public record ClickRedirect(UUID clickId, String destinationUrl) {
}
