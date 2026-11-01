package org.example.config;

import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class GatewayRoutes {

    @Bean
    RouteLocator serviceRoutes(RouteLocatorBuilder builder) {
        return builder.routes()
                .route("user-service", route -> route
                        .path("/api/auth/**", "/api/users/**", "/api/employees/**", "/api/departments/**")
                        .uri("lb://user-service"))
                .route("expense-service", route -> route
                        .path("/api/expense-claims/**", "/api/expense-categories/**")
                        .uri("lb://expense-service"))
                .route("approval-service", route -> route
                        .path("/api/claims/**")
                        .uri("lb://approval-service"))
                .route("reimbursement-service", route -> route
                        .path("/api/reimbursements/**", "/api/payment-transactions/**")
                        .uri("lb://reimbursement"))
                .build();
    }
}
