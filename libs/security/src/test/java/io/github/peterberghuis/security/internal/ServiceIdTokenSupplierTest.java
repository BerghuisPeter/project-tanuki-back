package io.github.peterberghuis.security.internal;

import org.junit.jupiter.api.Test;

import java.util.concurrent.Callable;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class ServiceIdTokenSupplierTest {

    private static final String AUDIENCE = "https://profile-service-abc.a.run.app";

    @Test
    void disabled_NeverFetchesAToken() {
        AtomicInteger calls = new AtomicInteger();
        ServiceIdTokenSupplier supplier = new ServiceIdTokenSupplier(false, "", () -> {
            calls.incrementAndGet();
            return "token";
        });

        assertTrue(supplier.getToken().isEmpty());
        assertEquals(0, calls.get());
    }

    @Test
    void enabled_ReturnsTheFetchedToken() {
        ServiceIdTokenSupplier supplier = new ServiceIdTokenSupplier(true, AUDIENCE, () -> "the-token");

        assertEquals("the-token", supplier.getToken().orElseThrow());
    }

    @Test
    void enabledButFetchFails_ReturnsEmptyInsteadOfThrowing() {
        Callable<String> failing = () -> {
            throw new IllegalStateException("no metadata server");
        };
        ServiceIdTokenSupplier supplier = new ServiceIdTokenSupplier(true, AUDIENCE, failing);

        assertTrue(supplier.getToken().isEmpty());
    }

    @Test
    void enabledButNoToken_ReturnsEmpty() {
        ServiceIdTokenSupplier supplier = new ServiceIdTokenSupplier(true, AUDIENCE, () -> null);

        assertTrue(supplier.getToken().isEmpty());
    }

    @Test
    void enabledWithoutAudience_FailsAtStartup() {
        assertThrows(IllegalStateException.class, () -> new ServiceIdTokenSupplier(true, " ", () -> "token"));
        assertThrows(IllegalStateException.class, () -> new ServiceIdTokenSupplier(true, null, () -> "token"));
    }
}
