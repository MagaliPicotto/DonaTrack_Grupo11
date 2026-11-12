FROM eclipse-temurin:17-jdk-alpine AS build

WORKDIR /app

COPY mvnw .
COPY .mvn .mvn
COPY pom.xml .
COPY src src

RUN chmod +x mvnw && ./mvnw -q -DskipTests package

FROM eclipse-temurin:17-jre-alpine

WORKDIR /app

RUN addgroup -S spring && adduser -S spring -G spring
# Carpeta de fotos (volumen fotos_data): tiene que existir y ser de spring para que el volumen herede el dueño.
RUN mkdir -p /app/uploads/donaciones && chown -R spring:spring /app/uploads
USER spring:spring

COPY --from=build /app/target/servicio-donaciones-y-donantes-*-exec.jar app.jar

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]
