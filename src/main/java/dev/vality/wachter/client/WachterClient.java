package dev.vality.wachter.client;

import dev.vality.wachter.tracing.TraceHeaderNormalizer;
import dev.vality.wachter.tracing.TraceHeaders;
import dev.vality.wachter.tracing.WoodyTraceContext;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.util.ObjectUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;

import java.util.Objects;

@Slf4j
@Component
@RequiredArgsConstructor
public class WachterClient {

    private final RestClient restClient;

    private static final byte[] EMPTY_BODY = new byte[0];

    public WachterClientResponse send(HttpServletRequest servletRequest, byte[] contentData, String url,
                                      String forwardedRoles) {
        var proxyHeaders = ProxyHeadersExtractor.extractHeaders(servletRequest);
        var traceHeaders = WoodyTraceContext.extractHeaders();

        var httpHeaders = new HttpHeaders();
        proxyHeaders.forEach(httpHeaders::addAll);
        httpHeaders.addAll(traceHeaders);
        if (StringUtils.hasText(forwardedRoles)) {
            httpHeaders.set(TraceHeaders.WOODY_META_ROLES, forwardedRoles);
        }

        var httpMethod = resolveMethod(servletRequest);
        log.info("-> Send request to {} {} | headers: {}", httpMethod, url,
                SensitiveHeadersMasker.mask(httpHeaders));

        var requestSpec = restClient.method(httpMethod)
                .uri(url)
                .headers(h -> h.addAll(httpHeaders));

        if (!ObjectUtils.isEmpty(contentData)) {
            requestSpec = requestSpec.body(contentData);
        }

        return requestSpec.exchange((request, response) -> {
            var status = response.getStatusCode();
            log.info("<- Receive response from {} {} | status: {}, headers: {}", httpMethod, url, status,
                    SensitiveHeadersMasker.mask(response.getHeaders()));
            var responseBody = Objects.requireNonNullElse(response.bodyTo(byte[].class), EMPTY_BODY);
            var responseHeaders = TraceHeaderNormalizer.normalizeResponse(response.getHeaders());
            return new WachterClientResponse(status, responseHeaders, responseBody);
        });
    }

    private HttpMethod resolveMethod(HttpServletRequest servletRequest) {
        try {
            return HttpMethod.valueOf(servletRequest.getMethod());
        } catch (IllegalArgumentException ex) {
            return HttpMethod.POST;
        }
    }

    public record WachterClientResponse(HttpStatusCode statusCode, HttpHeaders headers, byte[] body) {
    }
}
