package com.sportbet.gateway.filter;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sportbet.common.enums.ResultCodeEnum;
import com.sportbet.common.result.Result;
import com.sportbet.common.tenant.TenantContext;
import com.sportbet.gateway.properties.GatewayProperties;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

@Component
@Order(0)
public class GatewayTenantFilter extends OncePerRequestFilter {

    private final GatewayProperties properties;
    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    public GatewayTenantFilter(GatewayProperties properties, JdbcTemplate jdbcTemplate,
                               ObjectMapper objectMapper) {
        this.properties = properties;
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        if (!properties.isEnabled()) {
            filterChain.doFilter(request, response);
            return;
        }
        String tenantHeader = properties.getTenantHeader();
        String tenantVal = request.getHeader(tenantHeader);
        long tenantId = TenantContext.DEFAULT_TENANT_ID;
        if (StringUtils.hasText(tenantVal)) {
            try {
                tenantId = Long.parseLong(tenantVal);
            } catch (NumberFormatException ex) {
                tenantId = resolveTenantByCode(tenantVal);
            }
        }
        if (properties.isTenantValidationEnabled() && !isTenantActive(tenantId)) {
            response.setStatus(403);
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            response.getWriter().write(objectMapper.writeValueAsString(
                    Result.fail(ResultCodeEnum.FORBIDDEN.getCode(), "租户无效或已停用")));
            return;
        }
        TenantContext.setTenantId(tenantId);
        String locale = request.getHeader("Accept-Language");
        if (StringUtils.hasText(locale)) {
            TenantContext.setLocale(normalizeLocale(locale));
        }
        String timezone = request.getHeader("X-Timezone");
        if (StringUtils.hasText(timezone)) {
            TenantContext.setTimezone(timezone);
        }
        response.setHeader(tenantHeader, String.valueOf(tenantId));
        try {
            filterChain.doFilter(request, response);
        } finally {
            TenantContext.clear();
        }
    }

    private long resolveTenantByCode(String code) {
        try {
            Long id = jdbcTemplate.queryForObject(
                    "SELECT id FROM sys_tenant WHERE tenant_code = ? AND status = 1",
                    Long.class, code);
            return id != null ? id : TenantContext.DEFAULT_TENANT_ID;
        } catch (Exception e) {
            return TenantContext.DEFAULT_TENANT_ID;
        }
    }

    private boolean isTenantActive(long tenantId) {
        try {
            Integer status = jdbcTemplate.queryForObject(
                    "SELECT status FROM sys_tenant WHERE id = ?", Integer.class, tenantId);
            return status != null && status == 1;
        } catch (Exception e) {
            return tenantId == TenantContext.DEFAULT_TENANT_ID;
        }
    }

    private String normalizeLocale(String raw) {
        if (raw.contains(",")) {
            raw = raw.split(",")[0].trim();
        }
        if (raw.contains("-")) {
            String[] parts = raw.split("-");
            return parts[0].toLowerCase() + "_" + parts[1].toUpperCase();
        }
        return raw;
    }
}
