package com.sportbet.gateway.filter;

import com.sportbet.common.util.SnowflakeIdGenerator;
import com.sportbet.gateway.properties.GatewayProperties;
import com.sportbet.gateway.support.TraceIdContext;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;
import java.time.LocalDateTime;

@Component
@Order(100)
public class GatewayAccessLogFilter extends OncePerRequestFilter {

    private final GatewayProperties properties;
    private final JdbcTemplate jdbcTemplate;
    private final SnowflakeIdGenerator snowflakeIdGenerator;

    public GatewayAccessLogFilter(GatewayProperties properties, JdbcTemplate jdbcTemplate,
                                  SnowflakeIdGenerator snowflakeIdGenerator) {
        this.properties = properties;
        this.jdbcTemplate = jdbcTemplate;
        this.snowflakeIdGenerator = snowflakeIdGenerator;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        if (!properties.isEnabled() || !properties.isAccessLogEnabled()) {
            filterChain.doFilter(request, response);
            return;
        }
        long start = System.currentTimeMillis();
        try {
            filterChain.doFilter(request, response);
        } finally {
            persistLog(request, response, System.currentTimeMillis() - start);
        }
    }

    private void persistLog(HttpServletRequest request, HttpServletResponse response, long duration) {
        try {
            Long userId = null;
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth != null && auth.getPrincipal() != null) {
                try {
                    userId = Long.parseLong(auth.getPrincipal().toString());
                } catch (NumberFormatException ignored) {
                }
            }
            jdbcTemplate.update("""
                    INSERT INTO api_access_log (id, trace_id, user_id, method, uri, status_code, duration_ms,
                        client_ip, user_agent, api_version, create_time)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """,
                    snowflakeIdGenerator.nextId(),
                    TraceIdContext.get() != null ? TraceIdContext.get() : "",
                    userId,
                    request.getMethod(),
                    request.getRequestURI(),
                    response.getStatus(),
                    (int) duration,
                    request.getRemoteAddr(),
                    request.getHeader("User-Agent") != null ? request.getHeader("User-Agent") : "",
                    request.getHeader(properties.getApiVersionHeader()) != null
                            ? request.getHeader(properties.getApiVersionHeader())
                            : properties.getDefaultApiVersion(),
                    LocalDateTime.now());
        } catch (Exception ignored) {
        }
    }
}
