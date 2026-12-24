package ma.affilatelink.offer.controllers;

import ma.affilatelink.common.exceptions.ResourceOwnershipException;
import ma.affilatelink.offer.services.Viewer;
import ma.affilatelink.profil.api.Role;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Arrays;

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

    static Viewer viewer() {
        Long id = id();
        Role role = SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(authority -> authority != null && authority.startsWith("ROLE_"))
                .map(authority -> authority.substring("ROLE_".length()))
                .flatMap(name -> Arrays.stream(Role.values()).filter(r -> r.name().equals(name)))
                .findFirst()
                .orElseThrow(ResourceOwnershipException::new);
        return new Viewer(id, role);
    }
}
