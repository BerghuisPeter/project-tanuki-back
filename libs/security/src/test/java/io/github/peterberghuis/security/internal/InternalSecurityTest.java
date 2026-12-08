package io.github.peterberghuis.security.internal;

import io.github.peterberghuis.security.JwtAuthenticationFilter;
import io.github.peterberghuis.security.JwtSecurity;
import io.github.peterberghuis.security.JwtUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.core.annotation.Order;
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

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class InternalSecurityTest {

    @Test
    void enabledWithoutAudienceOrAllowedEmails_FailsBeforeBuildingAnything() {
        InternalAuthProperties properties = new InternalAuthProperties();
        properties.setEnabled(true);
        properties.setAllowedEmails(List.of("worker@tanuki-dev.iam.gserviceaccount.com"));
        assertThrows(IllegalStateException.class, () -> new InternalSecurity(properties).apply(mock(HttpSecurity.class)));

        properties.setAudience("https://service.a.run.app");
        properties.setAllowedEmails(List.of(" ", ""));
        assertThrows(IllegalStateException.class, () -> new InternalSecurity(properties).apply(mock(HttpSecurity.class)));
    }

    @Nested
    @SpringJUnitWebConfig(Enabled.class)
    @TestPropertySource(properties = {
            "jwt.secret=this-is-a-very-long-secret-key-that-is-at-least-32-bytes",
            "jwt.expiration=3600000",
            "jwt.refresh-expiration=3600000"
    })
    class WhenEnabled {

        @Autowired
        private WebApplicationContext context;
        @Autowired
        private JwtUtils jwtUtils;
        private MockMvc mockMvc;

        @BeforeEach
        void setUp() {
            mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        }

        @Test
        void withoutToken_Returns401() throws Exception {
            mockMvc.perform(get("/internal/thing")).andExpect(status().isUnauthorized());
        }

        @Test
        void withTokenThatIsNotAGoogleIdToken_Returns401() throws Exception {
            mockMvc.perform(get("/internal/thing").header("Authorization", "Bearer not-a-jwt"))
                    .andExpect(status().isUnauthorized());
        }

        @Test
        void aUserJwtCanNeverCallInternal() throws Exception {
            String userJwt = jwtUtils.generateToken(UUID.randomUUID(), "admin@example.com",
                    List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));

            mockMvc.perform(get("/internal/thing").header("Authorization", "Bearer " + userJwt))
                    .andExpect(status().isUnauthorized());
        }

        @Test
        void thePublicChainIsUnaffected() throws Exception {
            mockMvc.perform(get("/api/thing")).andExpect(status().isUnauthorized());
        }
    }

    @Nested
    @SpringJUnitWebConfig(Disabled.class)
    @TestPropertySource(properties = {
            "jwt.secret=this-is-a-very-long-secret-key-that-is-at-least-32-bytes",
            "jwt.expiration=3600000",
            "jwt.refresh-expiration=3600000"
    })
    class WhenDisabled {

        @Autowired
        private WebApplicationContext context;
        private MockMvc mockMvc;

        @BeforeEach
        void setUp() {
            mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        }

        @Test
        void internalIsOpen() throws Exception {
            mockMvc.perform(get("/internal/thing")).andExpect(status().isOk());
        }

        @Test
        void thePublicChainStillRequiresAuthentication() throws Exception {
            mockMvc.perform(get("/api/thing")).andExpect(status().isUnauthorized());
        }
    }

    @Configuration
    @EnableWebMvc
    @EnableWebSecurity
    @Import({InternalSecurity.class, JwtSecurity.class, JwtAuthenticationFilter.class, JwtUtils.class, Controller.class})
    static class Enabled {

        @Bean
        InternalAuthProperties internalAuthProperties() {
            InternalAuthProperties properties = new InternalAuthProperties();
            properties.setEnabled(true);
            properties.setAudience("https://service.a.run.app");
            properties.setAllowedEmails(List.of("worker@tanuki-dev.iam.gserviceaccount.com"));
            return properties;
        }

        @Bean
        @Order(1)
        SecurityFilterChain internalChain(HttpSecurity http, InternalSecurity internalSecurity) throws Exception {
            return internalSecurity.apply(http).build();
        }

        @Bean
        @Order(2)
        SecurityFilterChain mainChain(HttpSecurity http, JwtSecurity jwtSecurity) throws Exception {
            return jwtSecurity.apply(http, auth -> { }).build();
        }
    }

    @Configuration
    @EnableWebMvc
    @EnableWebSecurity
    @Import({InternalSecurity.class, JwtSecurity.class, JwtAuthenticationFilter.class, JwtUtils.class, Controller.class})
    static class Disabled {

        @Bean
        InternalAuthProperties internalAuthProperties() {
            InternalAuthProperties properties = new InternalAuthProperties();
            properties.setEnabled(false);
            return properties;
        }

        @Bean
        @Order(1)
        SecurityFilterChain internalChain(HttpSecurity http, InternalSecurity internalSecurity) throws Exception {
            return internalSecurity.apply(http).build();
        }

        @Bean
        @Order(2)
        SecurityFilterChain mainChain(HttpSecurity http, JwtSecurity jwtSecurity) throws Exception {
            return jwtSecurity.apply(http, auth -> { }).build();
        }
    }

    @RestController
    static class Controller {
        @GetMapping("/internal/thing")
        String internal() {
            return "internal";
        }

        @GetMapping("/api/thing")
        String api() {
            return "api";
        }
    }
}
