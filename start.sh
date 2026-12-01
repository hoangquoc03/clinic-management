#!/usr/bin/env bash
set -e

echo "======================================"
echo " Clinic Management - Startup"
echo "======================================"

# 1. Check Docker
if ! command -v docker >/dev/null 2>&1; then
    echo "ERROR: Docker is not installed or not in PATH."
    exit 1
fi

if ! docker info >/dev/null 2>&1; then
    echo "ERROR: Docker is not running."
    exit 1
fi

docker compose version >/dev/null 2>&1 || {
    echo "ERROR: Docker Compose is unavailable."
    exit 1
}

# 2. Prepare environment file
if [ ! -f .env ]; then
    if [ ! -f .env.example ]; then
        echo "ERROR: .env.example is missing."
        exit 1
    fi

    cp .env.example .env
    echo "Created .env from .env.example."
    echo "IMPORTANT: Change the default database passwords in .env."
fi

# 3. Build all Spring Boot JARs
services=(
    doctor-service
    patient-service
    appointment-service
    confirmation-service
    gateway
)

for service in "${services[@]}"; do
    echo ""
    echo "===== Building $service ====="

    if [ "$OS" = "Windows_NT" ]; then
        (
            cd "services/$service"
            ./gradlew.bat bootJar
        )
    else
        (
            cd "services/$service"
            chmod +x gradlew
            ./gradlew bootJar
        )
    fi
done

# 4. Build Docker images
echo ""
echo "===== Building Docker images ====="
docker compose build

# 5. Create external network if missing
echo ""
echo "===== Checking Docker network ====="
if ! docker network inspect clinic-network >/dev/null 2>&1; then
    docker network create clinic-network
else
    echo "Network clinic-network already exists."
fi

# 6. Create external database volumes if missing
echo ""
echo "===== Checking database volumes ====="
for volume in \
    doctor-postgres-data \
    patient-postgres-data \
    appointment-postgres-data \
    confirmation-postgres-data
do
    if ! docker volume inspect "$volume" >/dev/null 2>&1; then
        docker volume create "$volume"
    else
        echo "Volume $volume already exists."
    fi
done

# 7. Start all containers
echo ""
echo "===== Starting containers ====="
docker compose up -d

# 8. Show status
echo ""
echo "===== Container status ====="
docker compose ps

echo ""
echo "Startup command completed."
echo "API Gateway: http://localhost:8080"
