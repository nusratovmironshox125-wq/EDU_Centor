# syntax=docker/dockerfile:1
# Build from the repository root: docker build -f notification-service/Dockerfile .
# The build stage is the same in every service's Dockerfile, so BuildKit builds the project once for all images.
# The Maven image has Maven already: no wrapper download from Maven Central (which answers 429 to busy CI runners).
FROM maven:3.9-eclipse-temurin-21-alpine AS build
WORKDIR /workspace
COPY . .
RUN --mount=type=cache,target=/root/.m2,sharing=locked \
    mvn -B -q -DskipTests package

FROM eclipse-temurin:21-jre-alpine
RUN addgroup -S app && adduser -S app -G app
WORKDIR /app
COPY --from=build /workspace/notification-service/target/notification-service.jar app.jar
USER app
EXPOSE 8087
ENV SPRING_PROFILES_ACTIVE=docker
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "/app/app.jar"]
