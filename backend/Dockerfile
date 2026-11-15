# ============================================================================
# Stage 1: Build Application with Maven
# ============================================================================
FROM maven:3.9.9-eclipse-temurin-21-alpine AS builder
WORKDIR /workspace

# Cache dependency layer
COPY pom.xml .
COPY core-tenant/pom.xml core-tenant/
COPY core-security/pom.xml core-security/
COPY module-document/pom.xml module-document/
COPY module-rag/pom.xml module-rag/
COPY module-scheduler/pom.xml module-scheduler/
COPY app/pom.xml app/

RUN mvn dependency:go-offline -B || true

# Copy source code and build executable jar
COPY . .
RUN mvn clean package -DskipTests -B

# ============================================================================
# Stage 2: Minimal Distroless / Hardened Alpine JRE Runtime
# ============================================================================
FROM eclipse-temurin:21-jre-alpine AS runner

# Security: Create non-privileged system user and group
RUN addgroup -S appgroup && adduser -S appuser -G appgroup

WORKDIR /app

# Copy the executable boot jar from builder stage
COPY --from=builder /workspace/app/target/app-*.jar /app/application.jar

# Adjust permissions
RUN chown -R appuser:appgroup /app

USER appuser

EXPOSE 8080

ENV JAVA_OPTS="-XX:+UseG1GC -XX:MaxRAMPercentage=75.0 -XX:+ExitOnOutOfMemoryError -Djava.security.egd=file:/dev/./urandom"
ENV SPRING_PROFILES_ACTIVE="prod"

# Health check asserting Spring Boot Actuator liveness
HEALTHCHECK --interval=15s --timeout=5s --start-period=30s --retries=3 \
  CMD wget -q --spider http://localhost:8080/actuator/health || exit 1

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar /app/application.jar"]

