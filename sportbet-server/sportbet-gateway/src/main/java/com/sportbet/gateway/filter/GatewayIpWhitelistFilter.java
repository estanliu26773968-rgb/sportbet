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
import org.springframework.util.AntPathMatcher;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

@Component
@Order(2)
public class GatewayIpWhitelistFilter extends OncePerRequestFilter {

    private final GatewayProperties properties;
    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;
    private final AntPathMatcher pathMatcher = new AntPathMatcher();

    public GatewayIpWhitelistFilter(GatewayProperties properties, JdbcTemplate jdbcTemplate,
                                    ObjectMapper objectMapper) {
        this.properties = properties;
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        if (!properties.isEnabled() || !properties.isIpWhitelistEnabled()) {
            return true;
        }
        return !request.getRequestURI().startsWith("/api/open/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String clientIp = resolveClientIp(request);
        List<Map<String, Object>> rules = jdbcTemplate.queryForList("""
                SELECT ip_cidr, path_pattern FROM gateway_ip_whitelist
                WHERE tenant_id = ? AND status = 1
                """, TenantContext.getTenantId());
        if (rules.isEmpty()) {
            filterChain.doFilter(request, response);
            return;
        }
        boolean allowed = rules.stream().anyMatch(rule ->
                pathMatcher.match(String.valueOf(rule.get("path_pattern")), request.getRequestURI())
                        && matchIp(clientIp, String.valueOf(rule.get("ip_cidr"))));
        if (!allowed) {
            response.setStatus(403);
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            response.getWriter().write(objectMapper.writeValueAsString(
                    Result.fail(ResultCodeEnum.FORBIDDEN.getCode(), "IP不在白名单")));
            return;
        }
        filterChain.doFilter(request, response);
    }

    private String resolveClientIp(HttpServletRequest request) {
        String xff = request.getHeader("X-Forwarded-For");
        if (xff != null && !xff.isBlank()) {
            return xff.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }

    private boolean matchIp(String clientIp, String cidr) {
        if (cidr == null || cidr.isBlank()) return false;
        if (!cidr.contains("/")) {
            return cidr.equals(clientIp);
        }
        return clientIp.startsWith(cidr.split("/")[0].substring(0, cidr.indexOf('.') + 1));
    }
}
