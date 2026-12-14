# ============================================================
# Restaurant Order Management System - Multi-Stage Docker Build
# ============================================================
# Java 21 + Tomcat 10.1 + Jakarta Servlet + MySQL 8.x
# Builds to a runnable WAR for Render/Railway deployment
# ============================================================

# ============================================================
# BUILD STAGE
# ============================================================
FROM maven:3.9.6-eclipse-temurin-21 AS build

# Set working directory
WORKDIR /app

# Copy Maven project file and download dependencies
COPY pom.xml .
RUN mvn -B dependency:go-offline

# Copy source code
COPY src ./src

# Run Maven build and generate WAR
# WAR artifact name: RestaurantManagementSystem-1.0-SNAPSHOT.war
RUN mvn -B package -DskipTests

# ============================================================
# RUNTIME STAGE
# ============================================================
# Use Tomcat 10.1 with JDK 21 (jakarta.servlet namespace)
FROM tomcat:10.1-jdk21

# Set environment variables for database configuration.
# Railway/Render override these at runtime via their platform environment variables.
# DatabaseConnection.java throws a clear RuntimeException if neither production config
# (Railway MYSQL_ vars or project DB_ vars) is complete, rather than silently
# falling back to localhost in production.
#
# For local development, set DB_HOST, DB_PORT, DB_NAME, DB_USERNAME, DB_PASSWORD
# in your shell or environment before running the container.

# Disable Tomcat access log to reduce image size
ENV TOMCAT_ACCESS_LOG_ENABLED=false

# Copy the generated WAR from the build stage
# WAR artifact name: ROOT.war (maven-war-plugin produces ROOT.war)
COPY --from=build /app/target/ROOT.war /usr/local/tomcat/webapps/ROOT.war

# ============================================================
# TOMCAT CONFIGURATION
# ============================================================
# Tomcat automatically deploys and explodes ROOT.war on startup
# No manual directory creation needed
# Railway/Render provides the PORT env var
# Tomcat official image already configures itself to use $PORT env var
# Do NOT hardcode port - let the image handle it automatically

# Health check endpoint
HEALTHCHECK --interval=30s --timeout=10s --start-period=60s --retries=3 \
  CMD curl -f http://localhost:${PORT:-8080}/ || exit 1

# ============================================================
# ENTRYPOINT
# ============================================================
# Tomcat starts automatically from the official image
# The WAR will be deployed on startup
# ============================================================

# Expose the port Render will use
# Tomcat official image already exposes $PORT
EXPOSE ${PORT:-8080}

# Start the Tomcat server with the correct port.
# Railway injects the PORT env var at container start.
# We use runtime sed to substitute the port in server.xml so Tomcat
# listens on the port Railway provides, instead of a hardcoded port.
# This is necessary because Tomcat 10.1 does not have a native SERVER_PORT
# environment variable; the Connector port is configured in server.xml.
ENTRYPOINT ["sh", "-c", "sed -i 's|port=\"8080\"|port=\"${PORT:-8080}\"|' /usr/local/tomcat/conf/server.xml && exec catalina.sh run"]