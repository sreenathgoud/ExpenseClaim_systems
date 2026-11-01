package org.example.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class ExpenseClaimClient {

    private final RestClient restClient;

    public ExpenseClaimClient(
            RestClient.Builder restClientBuilder,
            @Value("${app.services.expense-service-url:http://localhost:8082}") String serviceUrl
    ) {
        this.restClient = restClientBuilder.baseUrl(serviceUrl).build();
    }

    public Long getClaimOwnerEmployeeId(Long claimId, String accessToken) {
        return getClaimOwnerEmployeeId(
                "/api/expense-claims/manager/{claimId}/owner", claimId, accessToken);
    }

    public Long getEmployeeClaimOwnerEmployeeId(Long claimId, String accessToken) {
        return getClaimOwnerEmployeeId(
                "/api/expense-claims/employee/{claimId}/owner", claimId, accessToken);
    }

    private Long getClaimOwnerEmployeeId(
            String path, Long claimId, String accessToken) {
        Long employeeId = restClient.get()
                .uri(path, claimId)
                .headers(headers -> headers.setBearerAuth(accessToken))
                .retrieve()
                .body(Long.class);
        if (employeeId == null) {
            throw new IllegalStateException(
                    "Expense service returned no owner for claim " + claimId);
        }
        return employeeId;
    }
}
