package com.incentivepay.api.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(new KeycloakRealmRoleConverter());
        return converter;
    }

    @Bean
    public HmacSignatureFilter hmacSignatureFilter(HmacProperties hmacProperties) {
        return new HmacSignatureFilter(hmacProperties);
    }

    /**
     * The dashboard is served from a different origin than this API (different
     * port in dev, different subdomain in prod), so every browser request is
     * cross-origin - without this, the browser blocks it at the CORS preflight
     * before HMAC/JWT auth is ever reached.
     */
    @Bean
    public CorsConfigurationSource corsConfigurationSource(CorsProperties corsProperties) {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(corsProperties.getAllowedOrigins());
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("Authorization", "Content-Type", "X-Signature", "X-Timestamp"));
        configuration.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http, HmacSignatureFilter hmacSignatureFilter,
                                            JwtAuthenticationConverter jwtAuthenticationConverter,
                                            CorsConfigurationSource corsConfigurationSource) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(cors -> cors.configurationSource(corsConfigurationSource))
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers("/actuator/health", "/actuator/info").permitAll()
                        .requestMatchers(HttpMethod.POST, "/v1/auth/register").permitAll()
                        .requestMatchers("/v1/admin/**").hasRole(Roles.INCENTIVE_ADMIN)
                        .requestMatchers(org.springframework.http.HttpMethod.POST, "/v1/rules/**").hasRole(Roles.INCENTIVE_ADMIN)
                        .requestMatchers(org.springframework.http.HttpMethod.PUT, "/v1/rules/**").hasRole(Roles.INCENTIVE_ADMIN)
                        .requestMatchers("/v1/rules/**").hasAnyRole(Roles.INCENTIVE_ADMIN, Roles.VIEWER, Roles.APPROVER, Roles.FINANCE_OPS)
                        .requestMatchers("/v1/disbursements/*/approve", "/v1/disbursements/*/reject").hasRole(Roles.APPROVER)
                        .requestMatchers(org.springframework.http.HttpMethod.POST, "/v1/imports/**").hasRole(Roles.INCENTIVE_ADMIN)
                        .requestMatchers("/v1/imports/**").hasAnyRole(Roles.INCENTIVE_ADMIN, Roles.VIEWER, Roles.APPROVER, Roles.FINANCE_OPS)
                        .requestMatchers(org.springframework.http.HttpMethod.POST, "/v1/participants/**", "/v1/events/**").hasRole(Roles.INCENTIVE_ADMIN)
                        .requestMatchers("/v1/**").hasAnyRole(Roles.INCENTIVE_ADMIN, Roles.APPROVER, Roles.FINANCE_OPS, Roles.VIEWER)
                        .anyRequest().authenticated())
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter)))
                .addFilterBefore(hmacSignatureFilter, BearerTokenAuthenticationFilter.class);

        return http.build();
    }
}
