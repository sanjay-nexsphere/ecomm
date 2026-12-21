# ---- build ----
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build

# Cache dependencies separately from sources
COPY pom.xml .
RUN mvn -q -DskipTests dependency:go-offline

COPY src ./src
RUN mvn -q -DskipTests package

# ---- runtime ----
FROM eclipse-temurin:21-jre-jammy

RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/* \
    && groupadd --system smashpoint \
    && useradd --system --gid smashpoint --home-dir /app --shell /usr/sbin/nologin smashpoint

WORKDIR /app
COPY --from=build /build/target/smashpoint-api-1.0.0.jar app.jar

RUN chown -R smashpoint:smashpoint /app
USER smashpoint

ENV SPRING_PROFILES_ACTIVE=prod \
    PORT=8080 \
    JAVA_MAX_RAM_PERCENTAGE=75

EXPOSE 8080

# The heap percentage is overridable so small hosts (e.g. a 2 GB EC2 instance
# running MySQL in the same Docker host) can leave memory for the database.
ENTRYPOINT ["sh", "-c", "exec java -XX:MaxRAMPercentage=${JAVA_MAX_RAM_PERCENTAGE} -jar app.jar"]
