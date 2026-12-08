package com.hrmspro.shared.security;

import com.hrmspro.modules.user.domain.User;
import java.util.UUID;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public final class SecurityActorResolver {

    private SecurityActorResolver() {}

    public static UUID currentUserId() {
        User user = currentUser();
        return user != null ? user.getId() : null;
    }

    public static String currentUserName() {
        User user = currentUser();
        if (user == null) {
            return "System";
        }
        return (user.getFirstName() + " " + user.getLastName()).trim();
    }

    public static String formatName(User user) {
        if (user == null) {
            return "System";
        }
        return (user.getFirstName() + " " + user.getLastName()).trim();
    }

    private static User currentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof AuthUserPrincipal principal) {
            return principal.getUser();
        }
        return null;
    }
}
