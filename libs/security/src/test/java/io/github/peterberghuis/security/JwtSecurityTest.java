package io.github.peterberghuis.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

import java.util.List;
import java.util.UUID;

import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringJUnitWebConfig(JwtSecurityTest.TestConfig.class)
@TestPropertySource(properties = {
        "jwt.secret=this-is-a-very-long-secret-key-that-is-at-least-32-bytes",
        "jwt.expiration=3600000",
        "jwt.refresh-expiration=3600000"
})
class JwtSecurityTest {

    @Autowired
    private WebApplicationContext context;
    @Autowired
    private JwtUtils jwtUtils;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    private String bearer() {
        return "Bearer " + jwtUtils.generateToken(UUID.randomUUID(), "user@example.com",
                List.of(new SimpleGrantedAuthority("ROLE_USER")));
    }

    @Test
    void protectedPath_WithoutToken_Returns401() throws Exception {
        mockMvc.perform(get("/secret")).andExpect(status().isUnauthorized());
    }

    @Test
    void protectedPath_WithValidToken_IsAllowed() throws Exception {
        mockMvc.perform(get("/secret").header("Authorization", bearer())).andExpect(status().isOk());
    }

    @Test
    void protectedPath_WithInvalidToken_Returns401() throws Exception {
        mockMvc.perform(get("/secret").header("Authorization", "Bearer not-a-jwt"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void servicePermitAllRule_IsOpenEvenWithInvalidToken() throws Exception {
        mockMvc.perform(get("/open")).andExpect(status().isOk());
        mockMvc.perform(get("/open").header("Authorization", "Bearer not-a-jwt")).andExpect(status().isOk());
    }

    @Test
    void servicePermitAllRule_AppliesOnlyToItsMethod() throws Exception {
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/open"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void healthEndpoint_IsOpen() throws Exception {
        mockMvc.perform(get("/actuator/health")).andExpect(status().isOk());
    }

    @Test
    void preflight_IsNotRejected() throws Exception {
        mockMvc.perform(options("/secret")).andExpect(status().is2xxSuccessful());
    }

    @Configuration
    @EnableWebMvc
    @EnableWebSecurity
    @Import({JwtSecurity.class, JwtAuthenticationFilter.class, JwtUtils.class, Controller.class})
    static class TestConfig {

        @Bean
        SecurityFilterChain chain(HttpSecurity http, JwtSecurity jwtSecurity) throws Exception {
            return jwtSecurity.apply(http, auth -> auth.requestMatchers(HttpMethod.GET, "/open").permitAll()).build();
        }
    }

    @RestController
    static class Controller {
        @GetMapping("/open")
        String open() {
            return "open";
        }

        @GetMapping("/secret")
        String secret() {
            return "secret";
        }

        @GetMapping("/actuator/health")
        String health() {
            return "up";
        }

        @org.springframework.web.bind.annotation.PostMapping("/open")
        String postOpen() {
            return "post";
        }
    }
}
