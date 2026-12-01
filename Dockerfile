# Export the existing React Native / Expo interface as a browser application.
FROM node:22-bookworm-slim AS web
WORKDIR /app/mobile
COPY mobile/package.json mobile/package-lock.json ./
RUN npm ci
COPY mobile/ ./
ENV EXPO_NO_DOTENV=1
ENV EXPO_PUBLIC_API_URL=same-origin
RUN npx expo export --platform web --output-dir dist-hosted

# Package the Java API together with the browser assets.
FROM maven:3.9-eclipse-temurin-21 AS backend
WORKDIR /app
COPY pom.xml ./
RUN mvn -B dependency:go-offline
COPY src/ ./src/
COPY --from=web /app/mobile/dist-hosted/ ./src/main/resources/static/
RUN mvn -B -DskipTests package

FROM eclipse-temurin:21-jre-jammy
WORKDIR /app
RUN groupadd --system app && useradd --system --gid app app
COPY --from=backend --chown=app:app /app/target/lostandfound-0.0.1-SNAPSHOT.jar ./app.jar
USER app
ENV SPRING_PROFILES_ACTIVE=cloud-demo
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=65.0 -XX:+UseSerialGC"
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
