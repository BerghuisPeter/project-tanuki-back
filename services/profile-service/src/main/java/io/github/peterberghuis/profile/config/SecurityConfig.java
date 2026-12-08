package io.github.peterberghuis.profile.config;

import io.github.peterberghuis.security.JwtSecurity;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

    /**
     * {@code /internal/**} is called by auth-service and goshuin-service without a token, so it is open here and must
     * be restricted at the network / Cloud Run level.
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, JwtSecurity jwtSecurity) throws Exception {
        return jwtSecurity.apply(http, auth -> auth.requestMatchers("/internal/**").permitAll()).build();
    }
}
