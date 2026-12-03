package com.smilezevil.hotelbooking.report;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.util.Set;

public record Requester(String username, String email, boolean admin) {

    private static final Set<String> ADMIN_ROLES = Set.of("ROLE_ADMIN", "ROLE_admin");

    public static Requester from(Authentication authentication) {
        boolean admin = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(ADMIN_ROLES::contains);
        if (authentication instanceof JwtAuthenticationToken jwt) {
            String username = jwt.getToken().getClaimAsString("preferred_username");
            return new Requester(username != null ? username : jwt.getName(),
                    jwt.getToken().getClaimAsString("email"), admin);
        }
        return new Requester(authentication.getName(), null, admin);
    }

    public boolean canSee(String ownerEmail) {
        return admin || (email != null && email.equalsIgnoreCase(ownerEmail));
    }
}