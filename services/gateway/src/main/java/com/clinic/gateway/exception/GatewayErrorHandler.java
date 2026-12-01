package com.clinic.gateway.exception;

import com.clinic.gateway.util.RequestIdUtil;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import org.springframework.boot.webflux.error.ErrorWebExceptionHandler;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

@Component
@Order(-2)
public class GatewayErrorHandler implements ErrorWebExceptionHandler {
    @Override
    public Mono<Void> handle(ServerWebExchange exchange, Throwable error) {
        HttpStatus status;
        String message;
        String category;

        if (isTimeout(error)) {
            status = HttpStatus.GATEWAY_TIMEOUT;
            message = "Downstream service timed out";
            category = "DOWNSTREAM_TIMEOUT";
        } else if (isConnection(error)) {
            status = HttpStatus.SERVICE_UNAVAILABLE;
            message = "Downstream service is unavailable";
            category = "CONNECTION_REFUSED";
        } else if (error instanceof ResponseStatusException responseError
                && responseError.getStatusCode().is4xxClientError()) {
            status = HttpStatus.valueOf(responseError.getStatusCode().value());
            message = responseError.getReason() == null
                    ? "Request could not be processed"
                    : responseError.getReason();
            category = "REQUEST_ERROR";
        } else if (isNoRoute(error)) {
            status = HttpStatus.NOT_FOUND;
            message = "No gateway route matches the requested path";
            category = "UNKNOWN_ROUTE";
        } else {
            status = HttpStatus.INTERNAL_SERVER_ERROR;
            message = "Gateway request failed";
            category = "INTERNAL_ERROR";
        }

        exchange.getResponse().setStatusCode(status);
        exchange.getResponse().getHeaders().setContentType(MediaType.APPLICATION_JSON);
        Object requestIdAttribute = exchange.getAttribute(RequestIdUtil.HEADER);
        String requestId = requestIdAttribute instanceof String
                ? (String) requestIdAttribute
                : null;
        if (requestId == null) {
            String clientId = exchange.getRequest().getHeaders().getFirst(RequestIdUtil.HEADER);
            requestId = RequestIdUtil.isValid(clientId) ? clientId : RequestIdUtil.generate();
        }
        exchange.getResponse().getHeaders().set(RequestIdUtil.HEADER, requestId);
        exchange.getAttributes().put("gatewayExceptionCategory", category);

        String json = "{\"timestamp\":\"" + Instant.now()
                + "\",\"status\":" + status.value()
                + ",\"error\":\"" + escape(status.getReasonPhrase())
                + "\",\"message\":\"" + escape(message)
                + "\",\"path\":\"" + escape(exchange.getRequest().getURI().getRawPath())
                + "\",\"requestId\":\"" + escape(requestId) + "\"}";
        DataBuffer buffer = exchange.getResponse().bufferFactory()
                .wrap(json.getBytes(StandardCharsets.UTF_8));
        return exchange.getResponse().writeWith(Mono.just(buffer));
    }

    private boolean isNoRoute(Throwable error) {
        String name = error.getClass().getName();
        return name.contains("NotFoundException") || name.contains("NoRouteFoundException");
    }

    private boolean isTimeout(Throwable error) {
        Throwable current = error;
        while (current != null) {
            if (current instanceof java.util.concurrent.TimeoutException
                    || current.getClass().getName().contains("ResponseTimeoutException")
                    || current.getClass().getName().contains("ReadTimeoutException")) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }

    private boolean isConnection(Throwable error) {
        Throwable current = error;
        while (current != null) {
            if (current instanceof java.net.ConnectException
                    || current.getClass().getName().contains("AnnotatedConnectException")
                    || current.getClass().getName().contains("ConnectException")) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }

    private String escape(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\r", "\\r")
                .replace("\n", "\\n");
    }
}
