package ma.affilatelink.affiliate.services;

import ma.affilatelink.affiliate.dto.response.ClickRedirect;

public interface ClickService {

    ClickRedirect registerClick(String linkCode, String ipAddress);
}
