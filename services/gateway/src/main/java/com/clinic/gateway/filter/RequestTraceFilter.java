
package com.clinic.gateway.filter;

import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.cloud.gateway.route.Route;
import org.springframework.cloud.gateway.support.ServerWebExchangeUtils;
import org.springframework.core.Ordered;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;

import com.clinic.gateway.util.RequestIdUtil;

import reactor.core.publisher.Mono;

@Component
public class RequestTraceFilter implements GlobalFilter, Ordered {

    private static final Logger LOGGER = LoggerFactory.getLogger(RequestTraceFilter.class);

    private static final String TRACE_HEADER = "X-Trace-Id";
    private static final String TRACE_MDC_KEY = "trace.id";

    private static final Pattern VALID_TRACE_ID = Pattern.compile("[A-Za-z0-9._~-]{1,128}");

    @Override
    public Mono<Void> filter(
            ServerWebExchange exchange,
            GatewayFilterChain chain) {

        long startedAt = System.nanoTime();

        // Preserve the existing request ID behavior.
        String clientRequestId = exchange.getRequest()
                .getHeaders()
                .getFirst(RequestIdUtil.HEADER);

        String requestId = RequestIdUtil.isValid(clientRequestId)
                ? clientRequestId
                : RequestIdUtil.generate();

        // Reuse an incoming trace ID when valid.
        String incomingTraceId = exchange.getRequest()
                .getHeaders()
                .getFirst(TRACE_HEADER);

        String traceId = incomingTraceId != null
                && VALID_TRACE_ID.matcher(incomingTraceId).matches()
                        ? incomingTraceId
                        : requestId;

        // Forward both headers to downstream services.
        ServerHttpRequest request = exchange.getRequest().mutate()
                .headers(headers -> {
                    headers.set(RequestIdUtil.HEADER, requestId);
                    headers.set(TRACE_HEADER, traceId);
                })
                .build();

        exchange.getResponse().getHeaders()
                .set(RequestIdUtil.HEADER, requestId);

        exchange.getResponse().getHeaders()
                .set(TRACE_HEADER, traceId);

        exchange.getAttributes()
                .put(RequestIdUtil.HEADER, requestId);

        exchange.getAttributes()
                .put(TRACE_HEADER, traceId);

        return chain.filter(exchange.mutate().request(request).build())
                .doFinally(signal -> {

                    Route route = exchange.getAttribute(
                            ServerWebExchangeUtils.GATEWAY_ROUTE_ATTR);

                    String routeId = route == null
                            ? "unknown"
                            : route.getId();

                    String status = exchange.getResponse().getStatusCode() == null
                            ? "0"
                            : String.valueOf(
                                    exchange.getResponse()
                                            .getStatusCode()
                                            .value());

                    Object exception = exchange.getAttribute(
                            "gatewayExceptionCategory");

                    // Set MDC only while writing this log event.
                    // This avoids leaking trace IDs across reactive requests.
                    try (MDC.MDCCloseable ignored = MDC.putCloseable(TRACE_MDC_KEY, traceId)) {

                        LOGGER.info(
                                "requestId={} method={} path={} routeId={} status={} responseTimeMs={} exception={}",
                                requestId,
                                exchange.getRequest().getMethod(),
                                exchange.getRequest().getURI().getRawPath(),
                                routeId,
                                status,
                                (System.nanoTime() - startedAt) / 1_000_000,
                                exception == null
                                        ? "-"
                                        : exception.getClass().getSimpleName());
                    }
                });
    }

    @Override
    public int getOrder() {
        return -100;
    }
}
