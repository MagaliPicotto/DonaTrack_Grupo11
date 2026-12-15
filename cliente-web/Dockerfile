FROM eclipse-temurin:17-jdk-alpine AS build

WORKDIR /app

COPY mvnw .
COPY .mvn .mvn
COPY pom.xml .
COPY src src

RUN tr -d '\r' < mvnw > mvnw.tmp && mv mvnw.tmp mvnw && chmod +x mvnw && ./mvnw -q -DskipTests package

FROM eclipse-temurin:17-jre-alpine

WORKDIR /app

# Agente de OpenTelemetry (observabilidad): manda métricas, trazas y logs a Grafana. Solo se activa si el
# docker-compose define JAVA_TOOL_OPTIONS=-javaagent:/otel/opentelemetry-javaagent.jar.
ADD --chmod=755 https://github.com/open-telemetry/opentelemetry-java-instrumentation/releases/latest/download/opentelemetry-javaagent.jar /otel/opentelemetry-javaagent.jar

RUN addgroup -S spring && adduser -S spring -G spring
USER spring:spring

COPY --from=build /app/target/cliente-web-*-exec.jar app.jar

EXPOSE 8085

ENTRYPOINT ["java", "-jar", "app.jar"]
