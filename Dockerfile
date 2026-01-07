# # Stage 1: Build the application
# FROM maven:3.9.5-eclipse-temurin-17 AS builder
# WORKDIR /app
# COPY pom.xml .
# RUN mvn dependency:go-offline -B
# COPY src ./src
# RUN mvn clean package -DskipTests
#
# # Stage 2: Create runtime image
# FROM eclipse-temurin:17-jre-alpine
# WORKDIR /app
# COPY --from=builder /app/target/user-service.jar /app/user-service.jar
# EXPOSE 8080
# ENV PORT=8080
# ENTRYPOINT ["java", "-jar", "/app/user-service.jar"]


# Stage 1: Build the application
FROM maven:3.9.5-eclipse-temurin-17-alpine AS builder
WORKDIR /app
COPY pom.xml .
RUN mvn dependency:go-offline -B
COPY src ./src
RUN mvn clean package -DskipTests
FROM eclipse-temurin:17-jdk-alpine AS jlink-builder
COPY --from=builder /app/target/user-service.jar /tmp/app.jar

# Create a custom JRE with only required modules
RUN $JAVA_HOME/bin/jlink \
    --add-modules java.base,java.logging,java.naming,java.xml,java.management,java.instrument,jdk.unsupported \
    --strip-debug \
    --no-man-pages \
    --no-header-files \
    --compress=2 \
    --output /javaruntime

# Stage 3: Create final minimal runtime image
FROM alpine:3.19

WORKDIR /app
RUN apk add --no-cache libstdc++
COPY --from=jlink-builder /javaruntime /opt/java/runtime
COPY --from=builder /app/target/user-service.jar /app/user-service.jar
ENV JAVA_HOME=/opt/java/runtime
ENV PATH="${JAVA_HOME}/bin:${PATH}"
EXPOSE 8080
ENV PORT=8080

RUN addgroup -g 1000 appuser && \
    adduser -D -u 1000 -G appuser appuser && \
    chown -R appuser:appuser /app

USER appuser
ENTRYPOINT ["java", "-jar", "/app/user-service.jar"]
