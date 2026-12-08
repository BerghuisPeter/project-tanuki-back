package io.github.peterberghuis.goshuin.client;

import feign.RequestInterceptor;
import io.github.peterberghuis.security.internal.ServiceIdTokenSupplier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpHeaders;

/**
 * Makes {@link ProfileClient} call profile-service's {@code /internal/**} with this service's identity token when
 * {@code app.profile-client.id-token.enabled=true}.
 *
 * <p>Deliberately not a {@code @Configuration}: this package is component-scanned, which would turn it into the default
 * configuration of every Feign client. It is only referenced from {@code @FeignClient(configuration = ...)}.
 */
public class ProfileClientConfiguration {

    @Bean
    ServiceIdTokenSupplier profileIdTokenSupplier(@Value("${app.profile-client.id-token.enabled:false}") boolean enabled,
                                                  @Value("${app.profile-client.id-token.audience:}") String audience) {
        return new ServiceIdTokenSupplier(enabled, audience);
    }

    @Bean
    RequestInterceptor profileIdTokenInterceptor(ServiceIdTokenSupplier idTokenSupplier) {
        return template -> idTokenSupplier.getToken()
                .ifPresent(token -> template.header(HttpHeaders.AUTHORIZATION, "Bearer " + token));
    }
}
