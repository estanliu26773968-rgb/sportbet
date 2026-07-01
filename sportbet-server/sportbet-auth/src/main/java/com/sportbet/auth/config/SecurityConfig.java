package com.sportbet.auth.config;



import com.sportbet.auth.filter.JwtAuthenticationFilter;

import com.sportbet.auth.properties.AuthProperties;

import com.sportbet.auth.properties.JwtProperties;

import org.springframework.boot.context.properties.EnableConfigurationProperties;

import org.springframework.context.annotation.Bean;

import org.springframework.context.annotation.Configuration;

import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;

import org.springframework.security.config.annotation.web.builders.HttpSecurity;

import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;

import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;

import org.springframework.security.config.http.SessionCreationPolicy;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import org.springframework.security.crypto.password.PasswordEncoder;

import org.springframework.security.web.SecurityFilterChain;

import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;



@Configuration

@EnableWebSecurity

@EnableMethodSecurity

@EnableConfigurationProperties({JwtProperties.class, AuthProperties.class})

public class SecurityConfig {



    @Bean

    public SecurityFilterChain securityFilterChain(HttpSecurity http,

                                                   JwtAuthenticationFilter jwtAuthenticationFilter,

                                                   SecurityExceptionHandler securityExceptionHandler) throws Exception {

        http

                .csrf(AbstractHttpConfigurer::disable)

                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))

                .exceptionHandling(ex -> ex

                        .authenticationEntryPoint(securityExceptionHandler)

                        .accessDeniedHandler(securityExceptionHandler))

                .authorizeHttpRequests(auth -> auth

                        .requestMatchers(SecurityPublicPaths.patterns()).permitAll()

                        .requestMatchers(org.springframework.http.HttpMethod.GET, "/api/health").permitAll()

                        .anyRequest().authenticated()

                )

                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();

    }



    @Bean

    public PasswordEncoder passwordEncoder() {

        return new BCryptPasswordEncoder();

    }

}
