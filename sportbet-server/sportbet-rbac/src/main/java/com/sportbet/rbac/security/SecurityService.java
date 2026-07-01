package com.sportbet.rbac.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component("ss")
public class SecurityService {

    public boolean hasPerm(String permission) {
        return hasAnyPerm(permission);
    }

    public boolean hasAnyPerm(String... permissions) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || permissions == null) {
            return false;
        }
        for (GrantedAuthority authority : auth.getAuthorities()) {
            String code = authority.getAuthority();
            if ("ROLE_SUPER_ADMIN".equals(code)) {
                return true;
            }
            for (String perm : permissions) {
                if (perm != null && perm.equals(code)) {
                    return true;
                }
            }
        }
        return false;
    }

    public boolean hasRole(String role) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) {
            return false;
        }
        String roleCode = "ROLE_" + role;
        return auth.getAuthorities().stream().anyMatch(a -> roleCode.equalsIgnoreCase(a.getAuthority()));
    }
}
