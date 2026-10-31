
# Build stage
FROM maven:3.9.9-eclipse-temurin-21 AS build

WORKDIR /app

COPY pom.xml .
COPY src ./src

RUN mvn clean package -DskipTests

# Runtime stage
FROM eclipse-temurin:21-jre

WORKDIR /app

COPY --from=build /app/target/*.jar app.jar
RUN mkdir -p /app/uploads/receipts && chown -R 10001:10001 /app
USER 10001:10001

EXPOSE 8082

ENTRYPOINT ["java", "-jar", "app.jar"]


