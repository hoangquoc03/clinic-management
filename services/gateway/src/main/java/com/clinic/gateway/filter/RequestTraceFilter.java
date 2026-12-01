package com.clinic.gateway.filter;

import com.clinic.gateway.util.RequestIdUtil;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.cloud.gateway.route.Route;
import org.springframework.cloud.gateway.support.ServerWebExchangeUtils;
import org.springframework.core.Ordered;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

@Component
public class RequestTraceFilter implements GlobalFilter, Ordered {
    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        long startedAt = System.nanoTime();
        String clientId = exchange.getRequest().getHeaders().getFirst(RequestIdUtil.HEADER);
        String requestId = RequestIdUtil.isValid(clientId) ? clientId : RequestIdUtil.generate();

        ServerHttpRequest request = exchange.getRequest().mutate()
                .header(RequestIdUtil.HEADER, requestId)
                .build();
        exchange.getResponse().getHeaders().set(RequestIdUtil.HEADER, requestId);
        exchange.getAttributes().put(RequestIdUtil.HEADER, requestId);

        return chain.filter(exchange.mutate().request(request).build())
                .doFinally(signal -> {
                    Route route = exchange.getAttribute(ServerWebExchangeUtils.GATEWAY_ROUTE_ATTR);
                    String routeId = route == null ? "unknown" : route.getId();
                    String status = exchange.getResponse().getStatusCode() == null
                            ? "0"
                            : String.valueOf(exchange.getResponse().getStatusCode().value());
                    Object exception = exchange.getAttribute("gatewayExceptionCategory");
                    // Query strings and request bodies are intentionally not logged.
                    org.slf4j.LoggerFactory.getLogger(RequestTraceFilter.class).info(
                            "requestId={} method={} path={} routeId={} status={} responseTimeMs={} exception={}",
                            requestId,
                            exchange.getRequest().getMethod(),
                            exchange.getRequest().getURI().getRawPath(),
                            routeId,
                            status,
                            (System.nanoTime() - startedAt) / 1_000_000,
                            exception == null ? "-" : exception.getClass().getSimpleName());
                });
    }

    @Override
    public int getOrder() {
        return -100;
    }
}
