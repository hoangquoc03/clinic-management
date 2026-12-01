# Clinic Management API Gateway

## Runtime

- Base URL: `http://localhost:8080`
- Spring Boot: `4.2.0`
- Spring Cloud release train: `2026.0.0`
- Spring Cloud Gateway: `spring-cloud-starter-gateway-server-webflux` 5.1.0
- Java: 17
- Security: disabled in this phase

## Routes

| Route ID | Gateway path | Downstream base URL |
|---|---|---|
| doctor-service | `/api/v1/doctors/**` | `http://localhost:8081` |
| patient-service | `/api/v1/patients/**` | `http://localhost:8082` |
| appointment-service | `/api/v1/appointments/**` | `http://localhost:8083` |
| confirmation-service | `/api/v1/confirmations/**` | `http://localhost:8084` |

Paths, query parameters, HTTP methods, and bodies are forwarded unchanged. POST, PUT, PATCH, and DELETE requests are not retried.

## Environment

| Variable | Default |
|---|---|
| `GATEWAY_PORT` | `8080` |
| `DOCTOR_SERVICE_URL` | `http://localhost:8081` |
| `PATIENT_SERVICE_URL` | `http://localhost:8082` |
| `APPOINTMENT_SERVICE_URL` | `http://localhost:8083` |
| `CONFIRMATION_SERVICE_URL` | `http://localhost:8084` |
| `CORS_ALLOWED_ORIGIN_PATTERNS` | `http://localhost:*` |
| `CORS_ALLOW_CREDENTIALS` | `true` |
| `GATEWAY_CONNECT_TIMEOUT_MS` | `3000` |
| `GATEWAY_RESPONSE_TIMEOUT` | `5s` |
| `GATEWAY_MAX_CONNECTIONS` | `500` |
| `GATEWAY_PENDING_ACQUIRE_TIMEOUT_MS` | `3000` |

## CORS

Allowed methods are GET, POST, PUT, PATCH, DELETE, and OPTIONS. Required headers are `Authorization`, `Content-Type`, `Accept`, `X-Request-ID`, and `Idempotency-Key`. Production must replace the localhost origin pattern with an explicit allowlist.

## Request tracing

A valid client `X-Request-ID` is 1-128 characters containing only letters, digits, `.`, `_`, `-`, or `~`. Invalid or missing values are replaced with a generated UUID. The ID is returned in the response and forwarded downstream.

## Errors

Errors use:

```json
{
  "timestamp": "2026-01-01T00:00:00Z",
  "status": 404,
  "error": "Not Found",
  "message": "No gateway route matches the requested path",
  "path": "/api/v1/unknown",
  "requestId": "trace-id"
}
```

Valid downstream 400, 404, 409, and 500 statuses are preserved. Connection failures become 503 and downstream timeouts become 504.

## Health

- `/actuator/health`
- `/actuator/info`

Only health and info are exposed. Health describes Gateway infrastructure and does not periodically probe downstream services.

## Rate limiting

Rate limiting is disabled. Redis and IP-based limiting are not configured. Authentication and authorization are disabled and the Gateway is not production-ready for public exposure until an authentication strategy is integrated.
