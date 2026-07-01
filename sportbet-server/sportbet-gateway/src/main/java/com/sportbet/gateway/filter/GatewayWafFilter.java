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
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;

@Component
@Order(1)
public class GatewayWafFilter extends OncePerRequestFilter {

    private static final Pattern SQL_INJECTION = Pattern.compile(
            "(?i)(\\bunion\\b.*\\bselect\\b|\\bdrop\\b\\s+\\btable\\b|'\\s*or\\s*'1'\\s*=\\s*'1|;;|--\\s)");
    private static final Pattern XSS = Pattern.compile("(?i)(<script|javascript:|onerror=|onload=)");

    private final GatewayProperties properties;
    private final ObjectMapper objectMapper;

    public GatewayWafFilter(GatewayProperties properties, ObjectMapper objectMapper) {
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        if (!properties.isEnabled() || !properties.isWafEnabled()) {
            filterChain.doFilter(request, response);
            return;
        }
        String query = request.getQueryString();
        if (query != null && (SQL_INJECTION.matcher(query).find() || XSS.matcher(query).find())) {
            block(response);
            return;
        }
        filterChain.doFilter(request, response);
    }

    private void block(HttpServletResponse response) throws IOException {
        response.setStatus(403);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write(objectMapper.writeValueAsString(
                Result.fail(ResultCodeEnum.FORBIDDEN.getCode(), "请求被安全策略拦截")));
    }
}
