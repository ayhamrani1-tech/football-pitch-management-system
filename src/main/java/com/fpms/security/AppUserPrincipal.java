package com.fpms.security;

import com.fpms.domain.Permission;
import com.fpms.domain.Role;
import com.fpms.domain.User;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;

/** Authenticated user carried in the security context. Never contains the password hash. */
public record AppUserPrincipal(Long id, String email, String fullName, Role role, Set<Permission> permissions,
                               boolean enabled) {

    public static AppUserPrincipal from(User user) {
        return new AppUserPrincipal(user.getId(), user.getEmail(), user.getFullName(), user.getRole(),
                user.effectivePermissions(), user.isEnabled());
    }

    public Collection<GrantedAuthority> authorities() {
        List<GrantedAuthority> list = new ArrayList<>();
        list.add(new SimpleGrantedAuthority("ROLE_" + role.name()));
        permissions.forEach(p -> list.add(new SimpleGrantedAuthority("PERM_" + p.name())));
        return list;
    }

    public boolean isStaff() {
        return role == Role.ADMIN || role == Role.EMPLOYEE;
    }
}
