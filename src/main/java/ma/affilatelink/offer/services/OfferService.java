
package ma.affilatelink.offer.services;

import ma.affilatelink.offer.dto.CreateOfferRequest;
import ma.affilatelink.offer.dto.OfferResponse;
import ma.affilatelink.offer.dto.UpdateOfferRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface OfferService {

    OfferResponse createOffer(Long advertiserId, CreateOfferRequest request);

    OfferResponse updateOffer(Long advertiserId, Long offerId, UpdateOfferRequest request);

    OfferResponse getOfferById(Viewer viewer, Long offerId);

    Page<OfferResponse> searchOffers(
            Viewer viewer,
            String niche,
            Long advertiserId,
            String tag,
            String keyword,
            Pageable pageable
    );

}
