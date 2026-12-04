package ma.affilatelink.offer.services;

import ma.affilatelink.offer.enums.CampaignStatus;
import ma.affilatelink.profil.api.Role;

import java.util.Objects;

public record Viewer(Long id, Role role) {

    public Viewer {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(role, "role");
    }

    public boolean canSeeCampaign(Long offerAdvertiserId, CampaignStatus status) {
        return switch (role) {
            case ADMIN -> true;
            case ADVERTISER -> Objects.equals(id, offerAdvertiserId);
            case PUBLISHER -> status == CampaignStatus.ACTIVE;
        };
    }
}
