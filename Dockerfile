FROM eclipse-temurin:21-jdk AS build
WORKDIR /app

COPY gradlew gradlew
COPY gradle gradle
COPY build.gradle.kts settings.gradle.kts gradle.properties ./
RUN chmod +x gradlew
RUN ./gradlew --no-daemon dependencies >/dev/null 2>&1 || true

COPY src src
RUN ./gradlew --no-daemon installDist

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/build/install/ssh-orchestrator-server /app/ssh-orchestrator-server

EXPOSE 8080
ENTRYPOINT ["/app/ssh-orchestrator-server/bin/ssh-orchestrator-server"]
