# Discovery Server

This standalone Spring Boot application runs a Netflix Eureka registry for the Expense Claim and Reimbursement Management System. Services register their network locations with Eureka and can discover other services by application name instead of relying on fixed host addresses.

## Prerequisites

- Java 21
- Maven 3.6.3 or later (or use the included Maven Wrapper)
- Network access to Maven Central for the first dependency download

Spring Boot 4.1.2 and Spring Cloud 2025.1.4 are used together. Spring Cloud 2025.1.4 supports Spring Boot 4.1.x.

## Run locally

From this directory, start the server with the Maven Wrapper:

```bash
./mvnw spring-boot:run
```

On Windows PowerShell, use:

```powershell
./mvnw.cmd spring-boot:run
```

The server listens on port `8761`. Open the Eureka dashboard at <http://localhost:8761/>.

## Registering other services

Each Spring Boot microservice that should appear in the registry needs the Eureka Client starter. With the Spring Cloud BOM imported in that service's Maven build, add:

```xml
<dependency>
    <groupId>org.springframework.cloud</groupId>
    <artifactId>spring-cloud-starter-netflix-eureka-client</artifactId>
</dependency>
```

Set a distinct application name and point the client at this server in that service's `application.properties`:

```properties
spring.application.name=expense-service
eureka.client.service-url.defaultZone=http://localhost:8761/eureka/
```

Replace `expense-service` with the service's own name. Keep the existing service port configured in that service. When services run in Docker Compose or another network, use the discovery server's reachable service hostname instead of `localhost`, for example `http://discovery-server:8761/eureka/`.

## Container

Build the application JAR with `./mvnw clean package`, then build and run the container:

```bash
docker build -t discovery-server .
docker run --rm -p 8761:8761 discovery-server
```

The dashboard is then available at <http://localhost:8761/>.
