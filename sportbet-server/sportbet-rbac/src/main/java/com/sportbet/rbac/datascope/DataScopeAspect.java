package com.sportbet.rbac.datascope;

import com.sportbet.rbac.service.RbacService;
import lombok.RequiredArgsConstructor;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Aspect
@Component
@RequiredArgsConstructor
public class DataScopeAspect {

    private final RbacService rbacService;

    @Around("@annotation(dataScope)")
    public Object around(ProceedingJoinPoint pjp, DataScope dataScope) throws Throwable {
        Long userId = currentUserId();
        if (userId == null) {
            return pjp.proceed();
        }
        DataScopeContext.ScopeParam param = rbacService.buildDataScopeParam(userId, dataScope.resource().name());
        param.setUserAlias(dataScope.userAlias());
        param.setAgentAlias(dataScope.agentAlias());
        param.setResourceType(dataScope.resource().name());
        DataScopeContext.set(param);
        try {
            return pjp.proceed();
        } finally {
            DataScopeContext.clear();
        }
    }

    private Long currentUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || auth.getPrincipal() == null) {
            return null;
        }
        try {
            return Long.parseLong(auth.getPrincipal().toString());
        } catch (NumberFormatException ex) {
            return null;
        }
    }
}
