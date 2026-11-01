package org.example;

import org.springframework.boot.actuate.info.InfoContributor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Map;

@Configuration
class ApplicationInfoConfiguration {
    @Bean
    InfoContributor approvalServiceInfoContributor() {
        return builder -> builder.withDetail("app", Map.of(
                "name", "approval-service",
                "description", "Expense Claim Approval Service"));
    }
}
