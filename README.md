# Clinic Management Microservices

A clinic management backend built with Spring Boot and PostgreSQL, organized as independent microservices and deployed with Docker Compose.

## 1. Architecture

The system contains five Spring Boot applications and four independent PostgreSQL databases.

| Application | Port | Database | Responsibility |
|---|---:|---|---|
| API Gateway | 8080 | None | Single entry point and request routing |
| Doctor Service | 8081 | doctor_db | Doctor profiles and schedules |
| Patient Service | 8082 | patient_db | Patient profiles and information |
| Appointment Service | 8083 | appointment_db | Appointment management |
| Confirmation Service | 8084 | confirmation_db | Appointment confirmation workflow |

Each business service owns its database. Services communicate over the internal Docker network.

External API requests should go through the API Gateway at `http://localhost:8080`.

## 2. Technology Stack

- Java 17
- Spring Boot
- Gradle Wrapper
- PostgreSQL 18
- Docker
- Docker Compose
- Spring Cloud Gateway

## 3. Prerequisites

Install the following software:

- Docker Desktop on Windows, or Docker Engine on Linux
- Docker Compose v2
- Java 17 is recommended for local development

Docker must be running before starting the application.

## 4. Environment Configuration

The project uses environment variables for database passwords.

Create your local environment file:

```bash
cp .env.example .env
```

Edit `.env` and replace the example passwords with your own values.

Required variables:

- `DOCTOR_DB_PASSWORD`
- `PATIENT_DB_PASSWORD`
- `APPOINTMENT_DB_PASSWORD`
- `CONFIRMATION_DB_PASSWORD`

Do not commit `.env` or real credentials to Git.

## 5. Start the Application

From the project root directory:

```bash
chmod +x start.sh
./start.sh
```

On Windows Git Bash, run:

```bash
./start.sh
```

The startup script:

1. Checks Docker and Docker Compose.
2. Creates `.env` from `.env.example` if `.env` does not exist.
3. Builds all five Spring Boot JAR files.
4. Builds the Docker images.
5. Creates the required Docker network and database volumes if missing.
6. Starts all services and databases using Docker Compose.
7. Displays container status.

The API Gateway is available at:

`http://localhost:8080`

## 6. Verify Services

Check container status:

```bash
docker compose ps
```

Check application logs:

```bash
docker compose logs -f
```

Check a specific service:

```bash
docker compose logs -f doctor-service
```

Example API endpoints:

```http
GET http://localhost:8080/api/v1/doctors
GET http://localhost:8080/api/v1/patients
GET http://localhost:8080/api/v1/appointments
GET http://localhost:8080/api/v1/confirmations
```

## 7. Stop the Application

Stop containers without deleting database data:

```bash
docker compose down
```

Start again:

```bash
docker compose up -d
```

Database data is stored in Docker named volumes.

**Do not use `docker compose down -v` unless you intentionally want to delete the database volumes and their data.**

## 8. Project Structure

```text
clinic-management/
├── services/
│   ├── doctor-service/
│   ├── patient-service/
│   ├── appointment-service/
│   ├── confirmation-service/
│   └── gateway/
├── compose.yaml
├── start.sh
├── .env.example
├── .gitignore
└── README.md
```

## 9. Notes

- Each business service owns its database.
- PostgreSQL databases are isolated by service credentials.
- Backend services communicate through the internal Docker network.
- Only the API Gateway publishes a host port by default.
- Database backups may contain sensitive patient information and must not be committed to the repository.
- Configure production credentials and security controls before public deployment.
