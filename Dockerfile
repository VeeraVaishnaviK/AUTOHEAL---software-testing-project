# Stage 1: Build React Frontend
FROM node:20-alpine AS frontend-build
WORKDIR /app/frontend
COPY frontend/package*.json ./
RUN npm ci
COPY frontend/ ./
RUN npm run build

# Stage 2: Build Spring Boot Backend (embedding frontend dist into static/)
FROM maven:3.9.9-eclipse-temurin-17 AS backend-build
WORKDIR /app/backend
COPY backend/pom.xml ./
RUN mvn dependency:go-offline -B
COPY backend/src ./src
COPY --from=frontend-build /app/frontend/dist ./src/main/resources/static
RUN mvn package -DskipTests

# Stage 3: Runtime with Java 17 + Headless Chromium
FROM eclipse-temurin:17-jre
WORKDIR /app

RUN apt-get update && apt-get install -y --no-install-recommends \
    chromium \
    chromium-driver \
    && rm -rf /var/lib/apt/lists/*

COPY --from=backend-build /app/backend/target/*.jar /app/app.jar
COPY sample-app /app/sample-app
COPY data /app/data

ENV PORT=10000 \
    CHROME_BIN=/usr/bin/chromium \
    CHROMEDRIVER_PATH=/usr/bin/chromedriver \
    AUTOHEAL_DATA_DIR=/app/data \
    AUTOHEAL_SAMPLE_APP_DIR=/app/sample-app

EXPOSE 10000
ENTRYPOINT ["java", "-Xmx512m", "-jar", "/app/app.jar"]
