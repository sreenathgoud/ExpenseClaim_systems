package org.example.service;

import org.example.config.JwtProperties;
import org.example.dto.LoginResponseDto;
import org.example.entity.Employee;
import org.example.entity.User;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Service
public class JwtTokenService {

    private final JwtEncoder jwtEncoder;
    private final JwtProperties properties;

    public JwtTokenService(JwtEncoder jwtEncoder, JwtProperties properties) {
        this.jwtEncoder = jwtEncoder;
        this.properties = properties;
    }

    public LoginResponseDto issueAccessToken(User user) {
        Instant issuedAt = Instant.now();
        Instant expiresAt = issuedAt.plus(properties.getAccessTokenTtl());
        JwtClaimsSet.Builder claims = JwtClaimsSet.builder()
                .issuer(properties.getIssuer())
                .issuedAt(issuedAt)
                .expiresAt(expiresAt)
                .subject(user.getUserId().toString())
                .claim("username", user.getUsername())
                .claim("role", user.getRole().name());
        Employee employee = user.getEmployee();
        if (employee != null) {
            Long employeeId = employee.getEmployeeId();
            Long departmentId = employee.getDepartment().getDepartmentId();
            claims.claim("employeeId", employeeId)
                    .claim("departmentId", departmentId);
            if (user.getRole() == User.Role.MANAGER
                    && employee.getDepartment().getManager() != null
                    && employeeId.equals(employee.getDepartment().getManager().getEmployeeId())) {
                List<Long> managedEmployeeIds = employee.getDepartment().getEmployees().stream()
                        .filter(departmentEmployee -> !employeeId.equals(departmentEmployee.getEmployeeId()))
                        .map(Employee::getEmployeeId)
                        .toList();
                claims.claim("managerDepartmentId", departmentId)
                        .claim("managedEmployeeIds", managedEmployeeIds);
            }
        }
        JwtClaimsSet jwtClaims = claims.build();
        JwsHeader header = JwsHeader.with(SignatureAlgorithm.RS256)
                .keyId(properties.getKeyId())
                .build();
        String token = jwtEncoder.encode(JwtEncoderParameters.from(header, jwtClaims)).getTokenValue();

        return new LoginResponseDto(
                token,
                "Bearer",
                properties.getAccessTokenTtl().toSeconds(),
                user.getUserId(),
                user.getUsername(),
                user.getRole()
        );
    }
}
