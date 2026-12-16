package dev.vality.wachter.client;

import dev.vality.wachter.tracing.TraceHeaders;
import lombok.experimental.UtilityClass;
import org.springframework.http.HttpHeaders;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Builds a copy of headers that is safe to write to logs: values of credential and
 * personal-data headers are replaced with a mask, header names are kept.
 */
@UtilityClass
public class SensitiveHeadersMasker {

    public static final String MASK = "***";

    private static final Set<String> SENSITIVE_HEADERS = Stream.of(
            HttpHeaders.AUTHORIZATION,
            HttpHeaders.PROXY_AUTHORIZATION,
            HttpHeaders.COOKIE,
            HttpHeaders.SET_COOKIE,
            HttpHeaders.SET_COOKIE2,
            TraceHeaders.WOODY_META_EMAIL,
            TraceHeaders.WOODY_META_USERNAME,
            TraceHeaders.ExternalHeaders.X_WOODY_META_EMAIL,
            TraceHeaders.ExternalHeaders.X_WOODY_META_USERNAME
    ).map(header -> header.toLowerCase(Locale.ROOT)).collect(Collectors.toSet());

    private static final List<String> SENSITIVE_NAME_PARTS = List.of(
            "token",
            "secret",
            "password",
            "passwd",
            "api-key",
            "apikey",
            "session",
            "credential",
            "signature"
    );

    public HttpHeaders mask(HttpHeaders headers) {
        var masked = new HttpHeaders();
        if (headers == null) {
            return masked;
        }
        headers.forEach((name, values) -> {
            if (isSensitive(name)) {
                masked.add(name, MASK);
            } else {
                masked.addAll(name, values);
            }
        });
        return masked;
    }

    private boolean isSensitive(String headerName) {
        var lowerCaseName = headerName.toLowerCase(Locale.ROOT);
        if (SENSITIVE_HEADERS.contains(lowerCaseName)) {
            return true;
        }
        for (var part : SENSITIVE_NAME_PARTS) {
            if (lowerCaseName.contains(part)) {
                return true;
            }
        }
        return false;
    }
}
