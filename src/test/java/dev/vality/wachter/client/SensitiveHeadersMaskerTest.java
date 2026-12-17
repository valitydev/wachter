package dev.vality.wachter.client;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;

import java.util.List;

import static dev.vality.wachter.client.SensitiveHeadersMasker.MASK;
import static dev.vality.wachter.tracing.TraceHeaders.ExternalHeaders.X_WOODY_META_EMAIL;
import static dev.vality.wachter.tracing.TraceHeaders.WOODY_META_EMAIL;
import static dev.vality.wachter.tracing.TraceHeaders.WOODY_META_ID;
import static dev.vality.wachter.tracing.TraceHeaders.WOODY_META_ROLES;
import static dev.vality.wachter.tracing.TraceHeaders.WOODY_META_USERNAME;
import static dev.vality.wachter.tracing.TraceHeaders.WOODY_TRACE_ID;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class SensitiveHeadersMaskerTest {

    @Test
    void shouldMaskCredentialAndPersonalDataHeaders() {
        var headers = new HttpHeaders();
        headers.add(HttpHeaders.AUTHORIZATION, "Bearer secret-token");
        headers.add(HttpHeaders.COOKIE, "session=abc");
        headers.add("X-Api-Key", "key-value");
        headers.add("X-Auth-Token", "token-value");
        headers.add("X-Client-Secret", "secret-value");
        headers.add(WOODY_META_EMAIL, "user@example.com");
        headers.add(WOODY_META_USERNAME, "user");
        headers.add(X_WOODY_META_EMAIL, "user@example.com");

        var masked = SensitiveHeadersMasker.mask(headers);

        for (var name : List.of(HttpHeaders.AUTHORIZATION, HttpHeaders.COOKIE, "X-Api-Key", "X-Auth-Token",
                "X-Client-Secret", WOODY_META_EMAIL, WOODY_META_USERNAME, X_WOODY_META_EMAIL)) {
            assertEquals(List.of(MASK), masked.get(name), name);
        }
        assertFalse(masked.toString().contains("user@example.com"));
        assertFalse(masked.toString().contains("secret"));
    }

    @Test
    void shouldKeepTechnicalHeaders() {
        var headers = new HttpHeaders();
        headers.add(HttpHeaders.CONTENT_TYPE, "application/x-thrift");
        headers.add(WOODY_TRACE_ID, "trace-id");
        headers.add(WOODY_META_ID, "subject-id");
        headers.add(WOODY_META_ROLES, "candlekeep:docs");
        headers.add("X-Request-ID", "request-id");

        var masked = SensitiveHeadersMasker.mask(headers);

        assertEquals("application/x-thrift", masked.getFirst(HttpHeaders.CONTENT_TYPE));
        assertEquals("trace-id", masked.getFirst(WOODY_TRACE_ID));
        assertEquals("subject-id", masked.getFirst(WOODY_META_ID));
        assertEquals("candlekeep:docs", masked.getFirst(WOODY_META_ROLES));
        assertEquals("request-id", masked.getFirst("X-Request-ID"));
    }

    @Test
    void shouldNotModifySourceHeaders() {
        var headers = new HttpHeaders();
        headers.add(WOODY_META_EMAIL, "user@example.com");

        SensitiveHeadersMasker.mask(headers);

        assertEquals("user@example.com", headers.getFirst(WOODY_META_EMAIL));
    }
}
