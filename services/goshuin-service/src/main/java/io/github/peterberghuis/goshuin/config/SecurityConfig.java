package io.github.peterberghuis.goshuin.config;

import io.github.peterberghuis.security.JwtSecurity;
import io.github.peterberghuis.security.internal.InternalSecurity;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

    /**
     * {@code /internal/**} is for the enrichment worker only: it is guarded by the worker's OIDC token, never by the
     * user JWT. Left open when {@code app.internal-auth.enabled=false} (local profile).
     */
    @Bean
    @Order(1)
    public SecurityFilterChain internalSecurityFilterChain(HttpSecurity http, InternalSecurity internalSecurity) throws Exception {
        return internalSecurity.apply(http).build();
    }

    @Bean
    @Order(2)
    public SecurityFilterChain securityFilterChain(HttpSecurity http, JwtSecurity jwtSecurity) throws Exception {
        return jwtSecurity.apply(http, auth -> auth
                .requestMatchers(HttpMethod.GET, "/api/v1/temples", "/api/v1/goshuin").permitAll()
        ).build();
    }
}
