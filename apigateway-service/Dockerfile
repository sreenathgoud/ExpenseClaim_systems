FROM maven:3.10.0-eclipse-temurin-27 AS build

WORKDIR /workspace

COPY mvnw pom.xml ./
COPY .mvn .mvn
RUN chmod +x mvnw && ./mvnw -B dependency:go-offline

COPY src ./src
RUN ./mvnw -B clean package -DskipTests

FROM eclipse-temurin:27-jre

WORKDIR /app

ARG JAR_FILE=target/apigateway-service-0.0.1-SNAPSHOT.jar
COPY --from=build --chown=10001:10001 /workspace/${JAR_FILE} /app/app.jar

ENV EUREKA_SERVER_URL=http://eureka-server:8761/eureka/

USER 10001:10001
EXPOSE 8080

ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-jar", "/app/app.jar"]
