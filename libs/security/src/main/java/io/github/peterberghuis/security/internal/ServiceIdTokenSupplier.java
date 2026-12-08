package io.github.peterberghuis.security.internal;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.auth.oauth2.IdTokenCredentials;
import com.google.auth.oauth2.IdTokenProvider;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Callable;

/**
 * Supplies the Google-signed OIDC identity token a service sends to another service's {@code /internal/**} endpoints
 * (verified there by {@link InternalSecurity}). The token is minted for the calling service's own service account
 * (on Cloud Run through the metadata server) with {@code audience} set to the target service's URL, and cached by the
 * Google client until shortly before it expires.
 *
 * <p>When disabled it never touches the Google credentials, so local development needs none. It never throws when a
 * token cannot be obtained: it logs and returns empty, and the target service decides whether an unauthenticated call is
 * acceptable (it is not once that service enforces the check, which then answers {@code 401}).
 */
@Slf4j
public class ServiceIdTokenSupplier {

    private final boolean enabled;
    private final String audience;
    private final Callable<String> tokenFetcher;

    public ServiceIdTokenSupplier(boolean enabled, String audience) {
        this(enabled, audience, new GoogleTokenFetcher(audience));
    }

    ServiceIdTokenSupplier(boolean enabled, String audience, Callable<String> tokenFetcher) {
        if (enabled && (audience == null || audience.isBlank())) {
            throw new IllegalStateException("An id token audience must be set when id token auth is enabled");
        }
        this.enabled = enabled;
        this.audience = audience;
        this.tokenFetcher = tokenFetcher;
    }

    public Optional<String> getToken() {
        if (!enabled) {
            return Optional.empty();
        }
        try {
            return Optional.ofNullable(tokenFetcher.call());
        } catch (Exception e) {
            log.warn("Could not get an identity token for audience {}; sending the request without one: {}",
                    audience, e.getMessage());
            return Optional.empty();
        }
    }

    private static final class GoogleTokenFetcher implements Callable<String> {

        private final String audience;
        private IdTokenCredentials credentials; // created on first use, guarded by this

        private GoogleTokenFetcher(String audience) {
            this.audience = audience;
        }

        @Override
        public synchronized String call() throws IOException {
            if (credentials == null) {
                GoogleCredentials applicationDefault = GoogleCredentials.getApplicationDefault();
                if (!(applicationDefault instanceof IdTokenProvider idTokenProvider)) {
                    throw new IllegalStateException("The application default credentials (" + applicationDefault.getClass().getSimpleName()
                            + ") cannot mint identity tokens; run on Cloud Run or use a service account");
                }
                credentials = IdTokenCredentials.newBuilder()
                        .setIdTokenProvider(idTokenProvider)
                        .setTargetAudience(audience)
                        // FORMAT_FULL puts the service account's email in the token, which InternalAuthFilter requires
                        .setOptions(List.of(IdTokenProvider.Option.FORMAT_FULL))
                        .build();
            }
            credentials.refreshIfExpired();
            return credentials.getIdToken().getTokenValue();
        }
    }
}
