package com.fpms.security;

import com.fpms.domain.Permission;
import com.fpms.domain.Role;
import com.fpms.exception.ApiException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

/**
 * Central role/permission decision point. Exposed as bean "perm" so controllers can use
 * {@code @PreAuthorize("@perm.check(authentication, 'MANAGE_BOOKINGS')")}.
 */
@Service("perm")
public class PermissionService {

    public boolean hasPermission(AppUserPrincipal user, Permission permission) {
        if (user == null || permission == null) {
            return false;
        }
        if (!user.enabled()) {
            return false;
        }
        if (user.role() == Role.ADMIN) {
            return true;
        }
        if (user.role() == Role.EMPLOYEE) {
            return user.permissions() != null && user.permissions().contains(permission);
        }
        return false;
    }

    public boolean check(Authentication authentication, String permission) {
        if (authentication == null || !(authentication.getPrincipal() instanceof AppUserPrincipal principal)) {
            return false;
        }
        Permission parsed;
        try {
            parsed = Permission.valueOf(permission);
        } catch (IllegalArgumentException ex) {
            return false;
        }
        return hasPermission(principal, parsed);
    }

    public boolean isAdmin(Authentication authentication) {
        return authentication != null
                && authentication.getPrincipal() instanceof AppUserPrincipal principal
                && principal.enabled()
                && principal.role() == Role.ADMIN;
    }

    public void require(AppUserPrincipal user, Permission permission) {
        if (!hasPermission(user, permission)) {
            throw ApiException.forbidden("You do not have permission to perform this action");
        }
    }
}
