# SportBet API — runtime image (requires pre-built jar)
# Build jar first:  cd sportbet-server && mvn clean package -DskipTests -pl sportbet-api -am
# Build image:      docker build -t sportbet-api:latest .

FROM eclipse-temurin:17-jre-jammy

LABEL maintainer="sportbet"
LABEL description="SportBet API - Spring Boot 3"

WORKDIR /app

RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/* \
    && groupadd -r sportbet && useradd -r -g sportbet sportbet

COPY target/sportbet-api-*.jar app.jar

RUN chown -R sportbet:sportbet /app

USER sportbet

EXPOSE 8080

ENV JAVA_OPTS="-Xms512m -Xmx1024m -XX:+UseG1GC"
ENV SPRING_PROFILES_ACTIVE=docker

HEALTHCHECK --interval=30s --timeout=10s --start-period=90s --retries=5 \
  CMD curl -f http://localhost:8080/api/health || exit 1

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
