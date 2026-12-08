package io.github.peterberghuis.auth.config;

import io.github.peterberghuis.auth.security.OAuth2AuthenticationSuccessHandler;
import io.github.peterberghuis.security.JwtSecurity;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@RequiredArgsConstructor
public class SecurityConfig {

    private final OAuth2AuthenticationSuccessHandler oAuth2AuthenticationSuccessHandler;

    /**
     * Static so the encoder can be created without this class, whose success handler depends on {@code AuthService},
     * which in turn needs the encoder.
     */
    @Bean
    public static PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain authServiceSecurityFilterChain(HttpSecurity http, JwtSecurity jwtSecurity) throws Exception {
        return jwtSecurity.apply(http, auth -> auth
                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/login", "/api/v1/auth/register",
                                "/api/v1/auth/refresh", "/api/v1/auth/oauth2/exchange").permitAll()
                        .requestMatchers("/oauth2/**", "/login/oauth2/**").permitAll())
                .oauth2Login(oauth2 -> oauth2.successHandler(oAuth2AuthenticationSuccessHandler))
                .build();
    }
}
