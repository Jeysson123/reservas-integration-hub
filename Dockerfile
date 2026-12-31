# One Dockerfile for both modules: docker build --build-arg MODULE=offers-api --build-arg PORT=8080 .
FROM maven:3.10.2-eclipse-temurin-27 AS build
ARG MODULE
WORKDIR /src
COPY pom.xml .
COPY offers-api/pom.xml offers-api/
COPY provider-simulator/pom.xml provider-simulator/
COPY ${MODULE}/src ${MODULE}/src
# Tests, formatting and coverage run in CI before the image is built.
RUN --mount=type=cache,target=/root/.m2,sharing=locked \
    mvn -B -ntp -pl ${MODULE} package -DskipTests -Dspotless.check.skip -Djacoco.skip

FROM eclipse-temurin:21-jre-alpine
ARG MODULE
ARG PORT
RUN addgroup -S app && adduser -S -G app app
WORKDIR /app
COPY --from=build --chown=app:app /src/${MODULE}/target/quarkus-app/ ./
USER app
ENV QUARKUS_HTTP_PORT=${PORT} \
    JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75 -Djava.util.logging.manager=org.jboss.logmanager.LogManager"
EXPOSE ${PORT}
HEALTHCHECK --interval=5s --timeout=3s --start-period=20s --retries=10 \
    CMD wget -q -O /dev/null http://127.0.0.1:${QUARKUS_HTTP_PORT}/q/health/ready || exit 1
ENTRYPOINT ["java", "-jar", "quarkus-run.jar"]
