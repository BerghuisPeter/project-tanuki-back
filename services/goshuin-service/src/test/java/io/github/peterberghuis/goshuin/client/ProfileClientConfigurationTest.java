package io.github.peterberghuis.goshuin.client;

import feign.RequestTemplate;
import io.github.peterberghuis.security.internal.ServiceIdTokenSupplier;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ProfileClientConfigurationTest {

    private final ProfileClientConfiguration configuration = new ProfileClientConfiguration();

    @Test
    void withAToken_SendsItAsBearer() {
        ServiceIdTokenSupplier supplier = mock(ServiceIdTokenSupplier.class);
        when(supplier.getToken()).thenReturn(Optional.of("the-id-token"));
        RequestTemplate template = new RequestTemplate();

        configuration.profileIdTokenInterceptor(supplier).apply(template);

        assertEquals("Bearer the-id-token", template.headers().get("Authorization").iterator().next());
    }

    @Test
    void withoutAToken_SendsNoAuthorizationHeader() {
        ServiceIdTokenSupplier supplier = mock(ServiceIdTokenSupplier.class);
        when(supplier.getToken()).thenReturn(Optional.empty());
        RequestTemplate template = new RequestTemplate();

        configuration.profileIdTokenInterceptor(supplier).apply(template);

        assertFalse(template.headers().containsKey("Authorization"));
    }

    @Test
    void disabledByDefaultSupplierNeverProducesAToken() {
        assertTrue(configuration.profileIdTokenSupplier(false, "").getToken().isEmpty());
    }

    @Test
    void enabledWithoutAudienceFailsAtStartup() {
        assertThrows(IllegalStateException.class, () -> configuration.profileIdTokenSupplier(true, ""));
    }
}
