package ma.affilatelink.affiliate.dto.response;

import ma.affilatelink.affiliate.enums.ConversionType;

import java.time.LocalDateTime;
import java.util.UUID;

public record ConversionResponse(
        Long id,
        UUID clickId,
        String orderId,
        ConversionType type,
        LocalDateTime createdAt
) {
}
