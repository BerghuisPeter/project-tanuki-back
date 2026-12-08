package io.github.peterberghuis.profile.config;

import io.github.peterberghuis.security.JwtSecurity;
import io.github.peterberghuis.security.internal.InternalSecurity;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

    /**
     * {@code /internal/**} is called by auth-service and goshuin-service. It requires their Google-signed identity
     * token when {@code app.internal-auth.enabled=true}, and is open to anyone otherwise. It is off by default for now
     * (see application.yml), so until it is switched on access must be restricted at the network / Cloud Run level.
     */
    @Bean
    @Order(1)
    public SecurityFilterChain internalSecurityFilterChain(HttpSecurity http, InternalSecurity internalSecurity) throws Exception {
        return internalSecurity.apply(http).build();
    }

    @Bean
    @Order(2)
    public SecurityFilterChain securityFilterChain(HttpSecurity http, JwtSecurity jwtSecurity) throws Exception {
        return jwtSecurity.apply(http, auth -> { }).build();
    }
}
