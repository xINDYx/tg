# syntax=docker/dockerfile:1
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /build
COPY pom.xml .
RUN mvn -B -e -q dependency:go-offline
COPY src ./src
RUN mvn -B -e -q package -DskipTests

FROM eclipse-temurin:17-jre
WORKDIR /app
ENV TZ=UTC
# The application JAR contains a Class-Path: lib/... entry in its manifest,
# so dependency JARs must sit next to it.
COPY --from=build /build/target/messenger-server.jar /app/messenger-server.jar
COPY --from=build /build/target/lib/                 /app/lib/
EXPOSE 5050
ENTRYPOINT ["java", "-jar", "/app/messenger-server.jar"]
