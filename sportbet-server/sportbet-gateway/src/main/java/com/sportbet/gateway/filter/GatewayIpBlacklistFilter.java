package com.sportbet.gateway.filter;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sportbet.common.enums.ResultCodeEnum;
import com.sportbet.common.result.Result;
import com.sportbet.gateway.properties.GatewayProperties;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.annotation.Order;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;

@Component
@Order(1)
public class GatewayIpBlacklistFilter extends OncePerRequestFilter {

    private static final String CACHE_KEY = "gateway:ip:blacklist";

    private final GatewayProperties properties;
    private final StringRedisTemplate redisTemplate;
    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    public GatewayIpBlacklistFilter(GatewayProperties properties, StringRedisTemplate redisTemplate,
                                    JdbcTemplate jdbcTemplate, ObjectMapper objectMapper) {
        this.properties = properties;
        this.redisTemplate = redisTemplate;
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        if (!properties.isEnabled() || !properties.isIpBlacklistEnabled()) {
            filterChain.doFilter(request, response);
            return;
        }
        String ip = resolveClientIp(request);
        if (isBlacklisted(ip)) {
            writeForbidden(response);
            return;
        }
        filterChain.doFilter(request, response);
    }

    private boolean isBlacklisted(String ip) {
        if (Boolean.TRUE.equals(redisTemplate.opsForSet().isMember(CACHE_KEY, ip))) {
            return true;
        }
        refreshCacheIfNeeded();
        return Boolean.TRUE.equals(redisTemplate.opsForSet().isMember(CACHE_KEY, ip));
    }

    private void refreshCacheIfNeeded() {
        if (Boolean.TRUE.equals(redisTemplate.hasKey(CACHE_KEY))) {
            return;
        }
        List<String> ips = jdbcTemplate.queryForList(
                "SELECT ip_address FROM gateway_ip_blacklist WHERE status = 1 AND (expire_time IS NULL OR expire_time > NOW())",
                String.class);
        if (!ips.isEmpty()) {
            redisTemplate.opsForSet().add(CACHE_KEY, ips.toArray(new String[0]));
            redisTemplate.expire(CACHE_KEY, Duration.ofMinutes(5));
        }
    }

    private String resolveClientIp(HttpServletRequest request) {
        String xff = request.getHeader("X-Forwarded-For");
        if (xff != null && !xff.isBlank()) {
            return xff.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }

    private void writeForbidden(HttpServletResponse response) throws IOException {
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write(objectMapper.writeValueAsString(Result.fail(ResultCodeEnum.FORBIDDEN)));
    }
}
