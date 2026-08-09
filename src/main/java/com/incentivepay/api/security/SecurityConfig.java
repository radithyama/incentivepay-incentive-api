package com.incentivepay.api.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.SecurityFilterChain;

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

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http, HmacSignatureFilter hmacSignatureFilter,
                                            JwtAuthenticationConverter jwtAuthenticationConverter) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/actuator/health", "/actuator/info").permitAll()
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
