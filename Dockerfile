# Build stage: compile and package the jar (dependencies are cached in their own layer).
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app
COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw -B -q dependency:go-offline
COPY src src
RUN ./mvnw -B -q package -DskipTests

# Runtime stage: JRE only, running as a non-root user.
FROM eclipse-temurin:21-jre
WORKDIR /app
RUN useradd --system --uid 1001 streampick
COPY --from=build /app/target/*.jar app.jar
USER streampick
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
