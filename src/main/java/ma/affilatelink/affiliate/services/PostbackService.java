package ma.affilatelink.affiliate.services;

import ma.affilatelink.affiliate.dto.request.PostbackRequest;
import ma.affilatelink.affiliate.dto.response.PostbackResult;

public interface PostbackService {

    PostbackResult register(Long advertiserId, PostbackRequest request);
}
