package io.github.peterberghuis.security;

import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.stereotype.Component;

/**
 * The security setup every service shares: CORS, no CSRF, stateless sessions, a bare 401 for unauthenticated requests
 * and the JWT filter. CORS preflight and {@code /actuator/health} are always open and everything else requires
 * authentication unless the service's own rules say otherwise.
 *
 * <pre>{@code
 * @Bean
 * SecurityFilterChain chain(HttpSecurity http, JwtSecurity jwtSecurity) throws Exception {
 *     return jwtSecurity.apply(http, auth -> auth.requestMatchers(HttpMethod.GET, "/api/v1/things").permitAll()).build();
 * }
 * }</pre>
 *
 * {@link #apply} returns the {@link HttpSecurity}, so a service can keep configuring it (for example OAuth2 login)
 * before building the chain.
 */
@Component
@RequiredArgsConstructor
public class JwtSecurity {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    public HttpSecurity apply(HttpSecurity http,
                              Customizer<AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry> serviceRules) throws Exception {
        return http
                .cors(Customizer.withDefaults())
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(e -> e
                        .authenticationEntryPoint((req, res, ex) -> res.sendError(HttpServletResponse.SC_UNAUTHORIZED)))
                .authorizeHttpRequests(auth -> {
                    auth.requestMatchers(HttpMethod.OPTIONS, "/**").permitAll();
                    auth.requestMatchers("/actuator/health").permitAll();
                    serviceRules.customize(auth);
                    auth.anyRequest().authenticated();
                })
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);
    }
}
