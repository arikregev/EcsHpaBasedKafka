# Stage 1: Build the application
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build

# Copy pom.xml and download dependencies
COPY pom.xml .
RUN mvn dependency:go-offline -B

# Copy source code and build
COPY src ./src
RUN mvn clean package -DskipTests -B

# Stage 2: Create the runtime image
FROM registry.access.redhat.com/ubi8/openjdk-21-runtime:latest

# Set working directory
WORKDIR /work

# Copy the built jar
COPY --from=build /build/target/*-runner.jar /work/application.jar

# Create directory for configuration
RUN mkdir -p /etc/kafka-autoscaler

# Expose port
EXPOSE 8080

# Set user
USER 185

# Run the application
ENTRYPOINT ["java", "-jar", "/work/application.jar"]

