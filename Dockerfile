# Stage 1: Build Spring Boot executable JAR with JDK 21
FROM eclipse-temurin:21-jdk-alpine AS builder

WORKDIR /build

# Copy Gradle wrapper & build scripts first for better layer caching
COPY gradlew ./
COPY gradle ./gradle
COPY build.gradle.kts settings.gradle.kts lombok.config ./
RUN chmod +x gradlew && ./gradlew --no-daemon dependencies || true

# Copy source and build bootJar
COPY src ./src
RUN ./gradlew --no-daemon clean bootJar

# Stage 2: Minimal JRE 21 Alpine runtime image
FROM eclipse-temurin:21-jre-alpine

WORKDIR /app

RUN addgroup -S app && adduser -S app -G app
COPY --from=builder /build/build/libs/*.jar /app/app.jar
RUN chown -R app:app /app

USER app

EXPOSE 8080

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
