FROM maven:3.10-eclipse-temurin-25-resolute AS build

WORKDIR /workspace
COPY mvnw pom.xml ./
COPY .mvn/ .mvn/
COPY src/ src/
RUN chmod +x mvnw && ./mvnw -B clean package -DskipTests

FROM eclipse-temurin:25-jre-alpine-3.22 AS runtime

WORKDIR /app
RUN addgroup -S spring && adduser -S spring -G spring
COPY --from=build --chown=spring:spring \
    /workspace/target/approval-service-0.0.1-SNAPSHOT.jar /app/app.jar

USER spring
EXPOSE 8083
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
