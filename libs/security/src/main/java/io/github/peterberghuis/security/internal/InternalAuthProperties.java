package io.github.peterberghuis.security.internal;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * Protects {@code /internal/**} with a Google-signed OIDC identity token (ENRICHMENT.md, section 5.5).
 * Enabled unless switched off, so a service that uses {@link InternalSecurity} and forgets to configure it fails to
 * start instead of exposing the endpoints. The local profile switches it off.
 */
@Data
@Configuration
@ConfigurationProperties(prefix = "app.internal-auth")
public class InternalAuthProperties {

    private boolean enabled = true;

    /**
     * Expected {@code aud} claim: the URL of this service, as the caller requested the token for it.
     */
    private String audience;

    /**
     * Emails of the service accounts allowed to call {@code /internal/**}; a comma-separated value binds to the list.
     */
    private List<String> allowedEmails = List.of();
}
