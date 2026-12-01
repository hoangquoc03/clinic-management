# Appointment Service Manual Testing

## Prerequisites

1. Set `DB_USERNAME` and `DB_PASSWORD` for PostgreSQL.
2. Start PostgreSQL and ensure `appointment_db` exists.
3. Start Doctor Service on port 8081 and Patient Service on port 8082.
4. Start Appointment Service on port 8083.
5. Import `postman/appointment-service.postman_collection.json`.
6. Set `baseUrl` to `http://localhost:8083`.

## Recommended Sequence

1. Run `Create Appointment` once. Copy `id` to `appointmentId` and `appointmentCode` to `appointmentCode`.
2. Run `Get Appointment`, `Get Appointment by Code`, `List Appointments`, and `Get Appointment Status`.
3. Run `Update Appointment Information`.
4. Run `Reschedule Appointment`.
5. Run `Confirm Appointment`.
6. Run `Check In Appointment`.
7. Run `Start Appointment`.
8. Run `Complete Appointment`.
9. Run `Get Appointment History`.

Use a separate appointment for cancel, reject, no-show, and soft-delete scenarios.

## Error Checks

- Missing or blank required fields: `400`.
- Unknown appointment ID: `404`.
- Doctor/patient unavailable or inactive: `422` or `502/503` according to the dependency failure.
- Duplicate overlap: `409`.
- Invalid status transition: `422`.
- Completed/cancelled/resolved appointments cannot be rescheduled or soft deleted: `422`.
- Retry the create request with the same `Idempotency-Key`: same appointment ID and code.
- Change the body while keeping the same `Idempotency-Key`: `409`.

## Security Note

Authentication and authorization are not implemented in this phase. Do not expose this service outside a trusted network before JWT/API Gateway security is configured.
