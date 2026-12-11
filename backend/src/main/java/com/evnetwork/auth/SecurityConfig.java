package com.evnetwork.auth;

import com.evnetwork.common.ApiError;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.*;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.*;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.*;

@Configuration
@ConditionalOnWebApplication
public class SecurityConfig {
  @Bean
  SecurityFilterChain security(HttpSecurity http, ObjectMapper mapper) throws Exception {
    var roles = new JwtGrantedAuthoritiesConverter();
    roles.setAuthoritiesClaimName("role");
    roles.setAuthorityPrefix("ROLE_");
    var converter = new JwtAuthenticationConverter();
    converter.setJwtGrantedAuthoritiesConverter(roles);
    org.springframework.security.web.AuthenticationEntryPoint unauthorized =
        (req, res, e) -> {
          res.setStatus(401);
          res.setContentType("application/json");
          mapper.writeValue(
              res.getOutputStream(), ApiError.of(401, "Valid bearer token required", Map.of()));
        };
    http.csrf(c -> c.disable())
        .cors(c -> {})
        .sessionManagement(c -> c.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .authorizeHttpRequests(
            c ->
                c.requestMatchers(
                        "/api/auth/login", "/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**")
                    .permitAll()
                    .requestMatchers("/api/reports/**")
                    .hasRole("OPERATOR")
                    .requestMatchers(org.springframework.http.HttpMethod.GET, "/api/**")
                    .hasAnyRole("VIEWER", "OPERATOR")
                    .requestMatchers("/api/**")
                    .hasRole("OPERATOR")
                    .anyRequest()
                    .denyAll())
        .exceptionHandling(
            c ->
                c.authenticationEntryPoint(unauthorized)
                    .accessDeniedHandler(
                        (req, res, e) -> {
                          res.setStatus(403);
                          res.setContentType("application/json");
                          mapper.writeValue(
                              res.getOutputStream(),
                              ApiError.of(403, "Role is not allowed", Map.of()));
                        }))
        .oauth2ResourceServer(
            c ->
                c.jwt(j -> j.jwtAuthenticationConverter(converter))
                    .authenticationEntryPoint(unauthorized));
    return http.build();
  }

  @Bean
  org.springframework.web.filter.CorsFilter corsFilter(
      @org.springframework.beans.factory.annotation.Qualifier("corsConfigurationSource")
          CorsConfigurationSource source,
      ObjectMapper mapper) {
    var filter = new org.springframework.web.filter.CorsFilter(source);
    filter.setCorsProcessor(
        new DefaultCorsProcessor() {
          @Override
          protected void rejectRequest(org.springframework.http.server.ServerHttpResponse response)
              throws java.io.IOException {
            response.setStatusCode(org.springframework.http.HttpStatus.FORBIDDEN);
            response
                .getHeaders()
                .setContentType(org.springframework.http.MediaType.APPLICATION_JSON);
            mapper.writeValue(
                response.getBody(),
                ApiError.of(
                    403,
                    "Origin is not allowed",
                    Map.of("origin", "Use the configured React origin")));
            response.flush();
          }
        });
    return filter;
  }

  @Bean
  org.springframework.boot.web.servlet.FilterRegistrationBean<
          org.springframework.web.filter.CorsFilter>
      corsRegistration(org.springframework.web.filter.CorsFilter filter) {
    var registration = new org.springframework.boot.web.servlet.FilterRegistrationBean<>(filter);
    registration.setEnabled(false);
    return registration;
  }

  @Bean
  CorsConfigurationSource corsConfigurationSource(@Value("${app.cors-origin}") String origin) {
    var config = new CorsConfiguration();
    config.setAllowedOrigins(List.of(origin));
    config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "OPTIONS"));
    config.setAllowedHeaders(List.of("Authorization", "Content-Type"));
    var source = new UrlBasedCorsConfigurationSource();
    source.registerCorsConfiguration("/**", config);
    return source;
  }
}
