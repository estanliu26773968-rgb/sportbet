package com.sportbet.auth.config;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;
import org.springframework.security.web.util.matcher.OrRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;

/**
 * Shared public (no JWT) path patterns for SecurityConfig and JwtAuthenticationFilter.
 */
public final class SecurityPublicPaths {

    private static final String[] PATTERNS = {
            "/actuator/health",
            "/actuator/info",
            "/actuator/prometheus",
            "/actuator/metrics",
            "/actuator/metrics/**",
            "/v3/api-docs/**",
            "/swagger-ui/**",
            "/swagger-ui.html",
            "/api/auth/register",
            "/api/auth/login",
            "/api/snapshot/health",
            "/api/v1/auth/**",
            "/api/v1/callback/**",
            "/third/casino/**",
            "/third/slot/**",
            "/third/payment/**",
            "/third/crypto/**",
            "/third/sportsbook/**",
            "/third/lottery/**",
            "/dev/sportsbook/**",
            "/dev/risk/**",
            "/ws/**"
    };

    private static final RequestMatcher MATCHER = buildMatcher();

    private SecurityPublicPaths() {
    }

    public static String[] patterns() {
        return PATTERNS.clone();
    }

    public static boolean matches(HttpServletRequest request) {
        return MATCHER.matches(request);
    }

    private static RequestMatcher buildMatcher() {
        AntPathRequestMatcher[] matchers = new AntPathRequestMatcher[PATTERNS.length + 1];
        for (int i = 0; i < PATTERNS.length; i++) {
            matchers[i] = new AntPathRequestMatcher(PATTERNS[i]);
        }
        matchers[PATTERNS.length] = new AntPathRequestMatcher("/api/health", "GET");
        return new OrRequestMatcher(matchers);
    }
}
