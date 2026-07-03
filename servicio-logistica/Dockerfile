FROM eclipse-temurin:21-jdk-alpine AS build

WORKDIR /build

COPY servicio-donaciones-y-donantes ./donaciones
WORKDIR /build/donaciones
RUN chmod +x mvnw && ./mvnw -q -DskipTests install

WORKDIR /build/logistica
COPY servicio-logistica .
RUN chmod +x mvnw && ./mvnw -q -DskipTests -Dmaven.compiler.release=21 package

FROM eclipse-temurin:21-jre-alpine

WORKDIR /app

RUN addgroup -S spring && adduser -S spring -G spring
USER spring:spring

COPY --from=build /build/logistica/target/servicio-logistica-*.jar app.jar

EXPOSE 8083

ENTRYPOINT ["java", "-jar", "app.jar"]
