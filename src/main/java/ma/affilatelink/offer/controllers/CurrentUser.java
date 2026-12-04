package ma.affilatelink.offer.controllers;

import ma.affilatelink.common.exceptions.ResourceOwnershipException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

final class CurrentUser {

    private CurrentUser() {
    }

    static Long id() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null) {
            throw new ResourceOwnershipException();
        }
        try {
            return Long.valueOf(authentication.getName());
        } catch (NumberFormatException e) {
            throw new ResourceOwnershipException();
        }
    }
}
