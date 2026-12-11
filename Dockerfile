# ==========================================
# STAGE 1: BUILD JAVA APPLICATION
# ==========================================

FROM maven:3.9-eclipse-temurin-17 AS build

WORKDIR /app/ggbackend

# Copy Maven configuration
COPY pom.xml .

# Download project dependencies
RUN mvn -B dependency:go-offline

# Copy backend source code
COPY . .

# Compile and package the application
RUN mvn -B clean package -DskipTests

# Copy runtime dependencies
RUN mvn -B dependency:copy-dependencies \
    -DincludeScope=runtime \
    -DoutputDirectory=target/dependency

# ==========================================
# STAGE 2: RUN JAVA APPLICATION
# ==========================================

FROM eclipse-temurin:17-jre

WORKDIR /app/ggbackend

# Copy compiled application
COPY --from=build /app/ggbackend/target/classes ./classes

# Copy runtime dependencies
COPY --from=build /app/ggbackend/target/dependency ./lib

# Create upload directories
RUN mkdir -p uploads/community uploads/routes

# Default server port
ENV PORT=7070

EXPOSE 7070

# Start Javalin backend
CMD ["java", "-cp", "classes:lib/*", "ggbackend.api.ApiServer"]