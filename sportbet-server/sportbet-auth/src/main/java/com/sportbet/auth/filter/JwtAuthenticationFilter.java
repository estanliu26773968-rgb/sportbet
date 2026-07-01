package com.sportbet.auth.filter;



import com.sportbet.auth.config.SecurityPublicPaths;
import com.sportbet.auth.provider.JwtTokenProvider;
import com.sportbet.auth.service.TokenService;
import com.sportbet.rbac.support.RbacAuthSupport;

import com.sportbet.common.enums.ResultCodeEnum;
import com.sportbet.common.security.RoleNormalizer;

import com.sportbet.common.result.Result;

import com.fasterxml.jackson.databind.ObjectMapper;

import io.jsonwebtoken.Claims;

import jakarta.servlet.FilterChain;

import jakarta.servlet.ServletException;

import jakarta.servlet.http.HttpServletRequest;

import jakarta.servlet.http.HttpServletResponse;

import org.springframework.http.HttpHeaders;

import org.springframework.http.MediaType;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import org.springframework.security.core.context.SecurityContextHolder;

import org.springframework.stereotype.Component;

import org.springframework.util.StringUtils;

import org.springframework.web.filter.OncePerRequestFilter;



import java.io.IOException;

import java.nio.charset.StandardCharsets;

import java.util.List;



@Component

public class JwtAuthenticationFilter extends OncePerRequestFilter {



    private final JwtTokenProvider jwtTokenProvider;

    private final TokenService tokenService;

    private final ObjectMapper objectMapper;

    private final RbacAuthSupport rbacAuthSupport;



    public JwtAuthenticationFilter(JwtTokenProvider jwtTokenProvider,

                                   TokenService tokenService,

                                   ObjectMapper objectMapper,

                                   RbacAuthSupport rbacAuthSupport) {

        this.jwtTokenProvider = jwtTokenProvider;

        this.tokenService = tokenService;

        this.objectMapper = objectMapper;

        this.rbacAuthSupport = rbacAuthSupport;

    }



    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return SecurityPublicPaths.matches(request);
    }

    @Override

    protected void doFilterInternal(HttpServletRequest request,

                                    HttpServletResponse response,

                                    FilterChain filterChain) throws ServletException, IOException {

        String token = resolveToken(request);

        if (StringUtils.hasText(token)) {

            if (!jwtTokenProvider.validateToken(token)) {

                writeUnauthorized(response, ResultCodeEnum.TOKEN_INVALID);

                return;

            }



            Claims claims = jwtTokenProvider.parseClaims(token);

            String role = RoleNormalizer.normalize(claims.get("role", String.class));

            if (!"REFRESH".equals(role)) {

                Long userId = Long.parseLong(claims.getSubject());

                if (!tokenService.validateSession(userId, token)) {

                    writeUnauthorized(response, ResultCodeEnum.TOKEN_INVALID);

                    return;

                }



                UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(

                        claims.getSubject(),

                        null,

                        rbacAuthSupport.loadAuthorities(userId, role)

                );

                SecurityContextHolder.getContext().setAuthentication(authentication);

            }

        }

        filterChain.doFilter(request, response);

    }



    private void writeUnauthorized(HttpServletResponse response, ResultCodeEnum code) throws IOException {

        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);

        response.setCharacterEncoding(StandardCharsets.UTF_8.name());

        response.setContentType(MediaType.APPLICATION_JSON_VALUE);

        response.getWriter().write(objectMapper.writeValueAsString(Result.fail(code)));

    }



    private String resolveToken(HttpServletRequest request) {

        String bearer = request.getHeader(HttpHeaders.AUTHORIZATION);

        if (StringUtils.hasText(bearer) && bearer.startsWith("Bearer ")) {

            return bearer.substring(7);

        }

        return null;

    }

}

