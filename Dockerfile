# Use Maven to build the application
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build

# Copy pom.xml and download dependencies
COPY pom.xml .
RUN mvn -B -q dependency:go-offline

# Copy source code and build the application
COPY src ./src
RUN mvn -B -q package -Dmaven.test.skip=true

# Use a smaller base image for the final image
FROM eclipse-temurin:21-jre
WORKDIR /app

# Copy the built JAR file from the build stage
COPY --from=build /build/target/breezystall-backend-*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
