# SportBet API — multi-stage build for CI/CD (version-locked SSOT)
# Build from repo root:
#   docker build -f deploy/docker/Dockerfile \
#     --build-arg GIT_COMMIT=$(git rev-parse --short HEAD) \
#     --build-arg BUILD_VERSION=1.0.0-SNAPSHOT \
#     -t sportbet-api:ci .

FROM maven:3.9.6-eclipse-temurin-17 AS builder
WORKDIR /build

ARG GIT_COMMIT=local
ARG BUILD_VERSION=1.0.0-SNAPSHOT
ENV GIT_COMMIT=${GIT_COMMIT}
ENV BUILD_VERSION=${BUILD_VERSION}

COPY sportbet-server sportbet-server

WORKDIR /build/sportbet-server
RUN mvn -B -DskipTests clean package -pl sportbet-api -am

FROM eclipse-temurin:17.0.10_7-jre-jammy
WORKDIR /app

ARG GIT_COMMIT=local
ARG BUILD_VERSION=1.0.0-SNAPSHOT

RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/* \
    && groupadd -r sportbet && useradd -r -g sportbet sportbet

COPY --from=builder /build/sportbet-server/sportbet-api/target/sportbet-api-*.jar app.jar
RUN chown -R sportbet:sportbet /app

USER sportbet
EXPOSE 8080

ENV JAVA_OPTS="-Xms512m -Xmx1024m -XX:+UseG1GC"
ENV SPRING_PROFILES_ACTIVE=docker
ENV GIT_COMMIT=${GIT_COMMIT}
ENV BUILD_VERSION=${BUILD_VERSION}

# SSOT health gate — CI waits for this before assertions
HEALTHCHECK --interval=15s --timeout=10s --start-period=120s --retries=8 \
  CMD curl -sf http://localhost:8080/api/snapshot/health | grep -q '"ssotReady":true' || exit 1

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
