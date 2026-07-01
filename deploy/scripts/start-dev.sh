#!/usr/bin/env bash
# SportBet one-command local dev starter (Linux / macOS)
# Starts Docker middleware + Spring Boot (docker profile) via mvn spring-boot:run
#
# Usage:
#   ./start-dev.sh                 # infra + API
#   ./start-dev.sh --infra-only    # only mysql/redis/rabbitmq
#   ./start-dev.sh --skip-infra    # only API (infra must already be up)

set -euo pipefail

INFRA_ONLY=false
SKIP_INFRA=false
MYSQL_HOST_PORT=3308
REDIS_HOST_PORT=6380
RABBIT_HOST_PORT=5672
API_PORT=8080

while [[ $# -gt 0 ]]; do
  case "$1" in
    --infra-only) INFRA_ONLY=true; shift ;;
    --skip-infra) SKIP_INFRA=true; shift ;;
    --mysql-port) MYSQL_HOST_PORT="$2"; shift 2 ;;
    --redis-port) REDIS_HOST_PORT="$2"; shift 2 ;;
    --rabbit-port) RABBIT_HOST_PORT="$2"; shift 2 ;;
    --api-port) API_PORT="$2"; shift 2 ;;
    *) echo "Unknown option: $1"; exit 1 ;;
  esac
done

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
DEPLOY_ROOT="$(cd "${SCRIPT_DIR}/.." && pwd)"
SERVER_ROOT="$(cd "${DEPLOY_ROOT}/../sportbet-server" && pwd)"
API_MODULE="${SERVER_ROOT}/sportbet-api"
COMPOSE_FILE="${DEPLOY_ROOT}/docker-compose.yml"

step() { echo "==> $1"; }

wait_healthy() {
  local name="$1"
  local timeout="${2:-180}"
  local elapsed=0
  while [[ $elapsed -lt $timeout ]]; do
    local status
    status="$(docker inspect --format '{{if .State.Health}}{{.State.Health.Status}}{{else}}running{{end}}' "$name" 2>/dev/null || true)"
    if [[ "$status" == "healthy" || "$status" == "running" ]]; then
      return 0
    fi
    sleep 3
    elapsed=$((elapsed + 3))
  done
  echo "Container '$name' not healthy within ${timeout}s"
  exit 1
}

echo ""
echo "SportBet Dev Launcher"
echo "Profile: docker | Middleware: Docker | API: mvn spring-boot:run"
echo ""

if [[ "$SKIP_INFRA" != "true" ]]; then
  step "Starting middleware (mysql, redis, rabbitmq)"
  docker compose -f "$COMPOSE_FILE" up -d mysql redis rabbitmq

  step "Waiting for middleware health checks"
  wait_healthy "sportbet-mysql" 180
  wait_healthy "sportbet-redis" 60
  wait_healthy "sportbet-rabbitmq" 120

  echo "Middleware ready."
  echo "  MySQL:    localhost:${MYSQL_HOST_PORT} (sportbet / sportbet123)"
  echo "  Redis:    localhost:${REDIS_HOST_PORT}"
  echo "  RabbitMQ: localhost:${RABBIT_HOST_PORT}, UI http://localhost:15672 (admin / admin)"
  echo ""
fi

if [[ "$INFRA_ONLY" == "true" ]]; then
  echo "InfraOnly mode: Spring Boot not started."
  exit 0
fi

step "Configuring Spring Boot environment"
export SPRING_PROFILES_ACTIVE=docker
export SPORTBET_MYSQL_HOST=localhost
export SPORTBET_MYSQL_PORT="${MYSQL_HOST_PORT}"
export SPORTBET_MYSQL_USER=sportbet
export SPORTBET_MYSQL_PASSWORD=sportbet123
export SPORTBET_REDIS_HOST=localhost
export SPORTBET_REDIS_PORT="${REDIS_HOST_PORT}"
export SPORTBET_RABBITMQ_HOST=localhost
export SPORTBET_RABBITMQ_PORT="${RABBIT_HOST_PORT}"
export SPORTBET_RABBITMQ_USER=admin
export SPORTBET_RABBITMQ_PASSWORD=admin
export SERVER_PORT="${API_PORT}"

step "Starting sportbet-api (mvn spring-boot:run)"
cd "$API_MODULE"
mvn spring-boot:run
