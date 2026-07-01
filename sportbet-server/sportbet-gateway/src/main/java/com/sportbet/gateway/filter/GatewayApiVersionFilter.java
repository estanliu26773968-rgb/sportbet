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
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Set;

@Component
@Order(1)
public class GatewayApiVersionFilter extends OncePerRequestFilter {

    private static final Set<String> SUPPORTED = Set.of("v1", "v2");

    private final GatewayProperties properties;
    private final ObjectMapper objectMapper;

    public GatewayApiVersionFilter(GatewayProperties properties, ObjectMapper objectMapper) {
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        if (!properties.isEnabled() || !properties.isApiVersionCheckEnabled()) {
            filterChain.doFilter(request, response);
            return;
        }
        String version = request.getHeader(properties.getApiVersionHeader());
        if (!StringUtils.hasText(version)) {
            version = properties.getDefaultApiVersion();
        }
        if (!SUPPORTED.contains(version)) {
            response.setStatus(400);
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            response.getWriter().write(objectMapper.writeValueAsString(
                    Result.fail(ResultCodeEnum.PARAM_ERROR.getCode(), "不支持的 API 版本: " + version)));
            return;
        }
        response.setHeader(properties.getApiVersionHeader(), version);
        filterChain.doFilter(request, response);
    }
}
