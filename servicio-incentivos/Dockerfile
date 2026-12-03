FROM eclipse-temurin:17-jdk-alpine AS build

WORKDIR /app

COPY mvnw .
COPY .mvn .mvn
COPY pom.xml .
COPY src src

RUN chmod +x mvnw && ./mvnw -q -DskipTests package

FROM eclipse-temurin:17-jre-alpine

WORKDIR /app

# Agente de OpenTelemetry (observabilidad): manda métricas, trazas y logs a Grafana. Solo se activa si el
# docker-compose define JAVA_TOOL_OPTIONS=-javaagent:/otel/opentelemetry-javaagent.jar.
ADD --chmod=755 https://github.com/open-telemetry/opentelemetry-java-instrumentation/releases/latest/download/opentelemetry-javaagent.jar /otel/opentelemetry-javaagent.jar

RUN addgroup -S spring && adduser -S spring -G spring
RUN mkdir -p /app/uploads/difusiones && chown -R spring:spring /app
USER spring:spring

COPY --from=build --chown=spring:spring /app/target/servicio-incentivos-*.jar app.jar

EXPOSE 8082

ENTRYPOINT ["java", "-jar", "app.jar"]
