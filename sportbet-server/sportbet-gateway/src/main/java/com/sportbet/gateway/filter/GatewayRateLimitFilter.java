package com.sportbet.gateway.filter;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sportbet.common.enums.ResultCodeEnum;
import com.sportbet.common.result.Result;
import com.sportbet.common.tenant.TenantContext;
import com.sportbet.gateway.properties.GatewayProperties;
import com.sportbet.gateway.support.TokenBucketRateLimiter;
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
@Order(3)
public class GatewayRateLimitFilter extends OncePerRequestFilter {

    private final GatewayProperties properties;
    private final TokenBucketRateLimiter rateLimiter;
    private final ObjectMapper objectMapper;
    private final JdbcTemplate jdbcTemplate;
    private final AntPathMatcher pathMatcher = new AntPathMatcher();

    public GatewayRateLimitFilter(GatewayProperties properties, TokenBucketRateLimiter rateLimiter,
                                  ObjectMapper objectMapper, JdbcTemplate jdbcTemplate) {
        this.properties = properties;
        this.rateLimiter = rateLimiter;
        this.objectMapper = objectMapper;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        if (!properties.isEnabled()) {
            filterChain.doFilter(request, response);
            return;
        }
        int qps = resolveQps(request.getRequestURI());
        String bucket = "tenant:" + TenantContext.getTenantId() + ":" + request.getRequestURI();
        if (!rateLimiter.tryAcquire(bucket, qps, 1)) {
            response.setStatus(429);
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            response.getWriter().write(objectMapper.writeValueAsString(Result.fail(ResultCodeEnum.SYSTEM_BUSY)));
            return;
        }
        filterChain.doFilter(request, response);
    }

    private int resolveQps(String uri) {
        if (!properties.isDynamicRateLimitEnabled()) {
            return properties.getGlobalRateLimitQps();
        }
        try {
            List<Map<String, Object>> rules = jdbcTemplate.queryForList("""
                    SELECT path_pattern, rate_limit_qps FROM gateway_rate_limit_rule
                    WHERE tenant_id = ? AND status = 1
                    """, TenantContext.getTenantId());
            for (Map<String, Object> rule : rules) {
                if (pathMatcher.match(String.valueOf(rule.get("path_pattern")), uri)) {
                    return ((Number) rule.get("rate_limit_qps")).intValue();
                }
            }
        } catch (Exception ignored) {
        }
        return properties.getGlobalRateLimitQps();
    }
}
