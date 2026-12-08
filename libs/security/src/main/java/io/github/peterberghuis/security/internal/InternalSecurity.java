package io.github.peterberghuis.security.internal;

import com.google.auth.oauth2.TokenVerifier;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Builds the security for {@code /internal/**}: guarded by a Google-signed OIDC identity token of one of the allowed
 * service accounts, never by the user JWT. It is a helper and not a chain of its own on purpose: every service scans
 * this package, but only the ones that serve {@code /internal/**} should have such a chain. Those declare it
 * explicitly, ahead of their main chain:
 *
 * <pre>{@code
 * @Bean
 * @Order(1)
 * SecurityFilterChain internalChain(HttpSecurity http, InternalSecurity internalSecurity) throws Exception {
 *     return internalSecurity.apply(http).build();
 * }
 * }</pre>
 *
 * When {@code app.internal-auth.enabled=false} the path is left open to everyone, with a warning.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class InternalSecurity {

    private static final String GOOGLE_ISSUER = "https://accounts.google.com";

    private final InternalAuthProperties properties;

    public HttpSecurity apply(HttpSecurity http) throws Exception {
        // Validated first, so a misconfigured service fails at startup before any chain is half built
        TokenVerifier tokenVerifier = null;
        List<String> allowedEmails = List.of();
        if (properties.isEnabled()) {
            String audience = properties.getAudience();
            allowedEmails = properties.getAllowedEmails().stream()
                    .map(String::trim)
                    .filter(email -> !email.isEmpty())
                    .toList();
            requireConfigured("audience", audience == null || audience.isBlank());
            requireConfigured("allowed-emails", allowedEmails.isEmpty());
            tokenVerifier = TokenVerifier.newBuilder()
                    .setAudience(audience)
                    .setIssuer(GOOGLE_ISSUER)
                    .build();
        }

        http
                .securityMatcher("/internal/**")
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS));

        if (tokenVerifier != null) {
            http
                    .authorizeHttpRequests(auth -> auth.anyRequest().authenticated())
                    .addFilterBefore(new InternalAuthFilter(tokenVerifier, allowedEmails),
                            UsernamePasswordAuthenticationFilter.class);
        } else {
            log.warn("app.internal-auth.enabled=false: /internal/** is open to anyone. Never use this outside local development.");
            http.authorizeHttpRequests(auth -> auth.anyRequest().permitAll());
        }
        return http;
    }

    private static void requireConfigured(String name, boolean missing) {
        if (missing) {
            throw new IllegalStateException("app.internal-auth." + name + " must be set when app.internal-auth.enabled=true");
        }
    }
}
