package com.sportbet.rbac.support;

import com.sportbet.rbac.domain.vo.RbacContextVO;
import com.sportbet.rbac.service.RbacService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Component
@RequiredArgsConstructor
public class RbacAuthSupport {

    private final RbacService rbacService;
    private final RbacRedisCache rbacRedisCache;

    public List<GrantedAuthority> loadAuthorities(Long userId, String fallbackRole) {
        Set<String> codes = new LinkedHashSet<>();
        RbacContextVO context = rbacRedisCache.getContext(userId);
        if (context == null) {
            context = rbacService.loadUserRbacContext(userId, fallbackRole);
            rbacRedisCache.cacheContext(userId, context);
        }
        if (context.getRoleCodes() != null) {
            for (String role : context.getRoleCodes()) {
                codes.add("ROLE_" + role);
            }
        } else if (fallbackRole != null) {
            codes.add("ROLE_" + fallbackRole);
        }
        if (context.getPermissions() != null) {
            codes.addAll(context.getPermissions());
        }
        List<GrantedAuthority> authorities = new ArrayList<>();
        for (String code : codes) {
            authorities.add(new SimpleGrantedAuthority(code));
        }
        return authorities;
    }

    public void refreshUserCache(Long userId) {
        rbacRedisCache.evict(userId);
    }
}
