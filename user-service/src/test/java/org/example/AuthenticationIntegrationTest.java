package org.example;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.ConstraintViolationException;
import org.example.dto.CreateEmployeeAccountRequestDto;
import org.example.entity.User;
import org.example.entity.Department;
import org.example.entity.Employee;
import org.example.repository.DepartmentRepository;
import org.example.repository.EmployeeRepository;
import org.example.repository.UserRepository;
import org.example.TestJwtConfiguration;
import org.example.service.EmployeeService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:auth_test",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "eureka.client.enabled=false"
})
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestJwtConfiguration.class)
class AuthenticationIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EmployeeRepository employeeRepository;

    @Autowired
    private DepartmentRepository departmentRepository;

    @Autowired
    private EmployeeService employeeService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtDecoder jwtDecoder;

    @Autowired
    private ObjectMapper objectMapper;

    @BeforeEach
    void cleanUsers() {
        departmentRepository.findAll().forEach(department -> {
            department.setManager(null);
            departmentRepository.save(department);
        });
        employeeRepository.deleteAll();
        userRepository.deleteAll();
        departmentRepository.deleteAll();
    }

    @Test
    void loginIssuesUsableBearerTokenAndProtectedEndpointRequiresIt() throws Exception {
        User user = createUser("admin", "correct-password", User.Role.ADMIN, true);

        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"admin","password":"correct-password"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").value(28800))
                .andExpect(jsonPath("$.userId").value(user.getUserId()))
                .andExpect(jsonPath("$.role").value("ADMIN"))
                .andReturn();

        String token = objectMapper.readTree(result.getResponse().getContentAsString())
                .get("accessToken").asText();

        mockMvc.perform(get("/api/users"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/users").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    void managerTokenIncludesOnlyAssignedDepartmentEmployees() throws Exception {
        Department department = createDepartment("Engineering");
        User managerUser = createUser(
                "manager", "manager-password", User.Role.MANAGER, true);
        Employee manager = createEmployee(
                managerUser, department, "Department Manager", "manager@example.com");
        User employeeUser = createUser(
                "employee", "employee-password", User.Role.EMPLOYEE, true);
        Employee employee = createEmployee(
                employeeUser, department, "Department Employee", "employee@example.com");
        Department otherDepartment = createDepartment("Finance");
        User otherUser = createUser(
                "other", "other-password", User.Role.EMPLOYEE, true);
        createEmployee(
                otherUser, otherDepartment, "Other Department Employee", "other@example.com");
        department.setManager(manager);
        departmentRepository.saveAndFlush(department);

        String accessToken = login("manager", "manager-password");
        var claims = jwtDecoder.decode(accessToken).getClaims();

        assertEquals(manager.getEmployeeId().longValue(),
                ((Number) claims.get("employeeId")).longValue());
        assertEquals(department.getDepartmentId().longValue(),
                ((Number) claims.get("departmentId")).longValue());
        assertEquals(department.getDepartmentId().longValue(),
                ((Number) claims.get("managerDepartmentId")).longValue());
        assertEquals(List.of(employee.getEmployeeId().longValue()),
                ((List<?>) claims.get("managedEmployeeIds")).stream()
                        .map(value -> ((Number) value).longValue())
                        .toList());
    }

    @Test
    void loginRejectsInvalidPassword() throws Exception {
        createUser("employee", "correct-password", User.Role.EMPLOYEE, true);

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"employee","password":"wrong-password"}
                                """))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void loginRejectsInactiveAccount() throws Exception {
        createUser("inactive", "correct-password", User.Role.EMPLOYEE, false);

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"inactive","password":"correct-password"}
                                """))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void loginRejectsMissingCredentials() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"","password":""}
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void adminCreatesManagerAccountAndProfileWithSelectedRole() throws Exception {
        createUser("admin", "admin-password", User.Role.ADMIN, true);
        Department department = createDepartment("Finance");
        String adminToken = login("admin", "admin-password");

        MvcResult result = mockMvc.perform(post("/api/employees")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "new-employee",
                                  "password": "employee-password",
                                  "fullName": "New Employee",
                                  "email": "new-employee@example.com",
                                  "departmentId": %d,
                                  "role": "MANAGER"
                                }
                                """.formatted(department.getDepartmentId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.username").value("new-employee"))
                .andExpect(jsonPath("$.fullName").value("New Employee"))
                .andReturn();

        long createdUserId = objectMapper.readTree(result.getResponse().getContentAsString())
                .get("userId").asLong();
        User createdUser = userRepository.findById(createdUserId).orElseThrow();
        assertEquals(User.Role.MANAGER, createdUser.getRole());
        assertTrue(createdUser.isActive());
        assertNotEquals("employee-password", createdUser.getPasswordHash());
        assertEquals(1, employeeRepository.count());
    }

    @Test
    void employeeCannotCreateAccountsOrReadAnotherEmployeesProfile() throws Exception {
        Department department = createDepartment("Engineering");
        User employee = createUser("employee", "employee-password", User.Role.EMPLOYEE, true);
        Employee profile = createEmployee(employee, department, "Employee One", "one@example.com");
        String token = login("employee", "employee-password");

        mockMvc.perform(post("/api/employees")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "forbidden",
                                  "password": "password123",
                                  "fullName": "Forbidden User",
                                  "email": "forbidden@example.com",
                                  "departmentId": %d
                                }
                                """.formatted(department.getDepartmentId())))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/employees/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.employeeId").value(profile.getEmployeeId()));
        mockMvc.perform(get("/api/employees/" + profile.getEmployeeId())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/users/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(employee.getUserId()));
    }

    @Test
    void employeeCannotChangeRoleThroughProfileUpdateOrAdminAccessEndpoint() throws Exception {
        User employee = createUser("employee", "employee-password", User.Role.EMPLOYEE, true);
        String token = login("employee", "employee-password");

        mockMvc.perform(put("/api/users/me")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"employee-renamed","role":"ADMIN","active":true}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("EMPLOYEE"));

        mockMvc.perform(patch("/api/users/" + employee.getUserId() + "/access")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"role":"ADMIN","active":true}
                                """))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminCanChangeAccountRoleAndDeactivateIt() throws Exception {
        createUser("admin", "admin-password", User.Role.ADMIN, true);
        User employee = createUser("employee", "employee-password", User.Role.EMPLOYEE, true);
        String adminToken = login("admin", "admin-password");

        mockMvc.perform(patch("/api/users/" + employee.getUserId() + "/access")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"role":"MANAGER","active":false}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("MANAGER"))
                .andExpect(jsonPath("$.active").value(false));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"employee","password":"employee-password"}
                                """))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void employeeAccountCreationRollsBackWhenDepartmentDoesNotExist() throws Exception {
        createUser("admin", "admin-password", User.Role.ADMIN, true);
        String token = login("admin", "admin-password");

        mockMvc.perform(post("/api/employees")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "rollback-user",
                                  "password": "employee-password",
                                  "fullName": "Rollback User",
                                  "email": "rollback@example.com",
                                  "departmentId": 99999,
                                  "role": "EMPLOYEE"
                                }
                                """))
                .andExpect(status().isNotFound());

        org.junit.jupiter.api.Assertions.assertFalse(userRepository.existsByUsername("rollback-user"));
        org.junit.jupiter.api.Assertions.assertEquals(0, employeeRepository.count());
    }

    @Test
    void employeeAccountCreationRollsBackIfProfilePersistenceFails() {
        Department department = createDepartment("Operations");

        assertThrows(ConstraintViolationException.class, () -> employeeService.createEmployeeAccount(
                new CreateEmployeeAccountRequestDto(
                        "rollback-profile",
                        "employee-password",
                        null,
                        "rollback-profile@example.com",
                        department.getDepartmentId(),
                        User.Role.EMPLOYEE)));

        assertFalse(userRepository.existsByUsername("rollback-profile"));
        assertEquals(0, employeeRepository.count());
    }

    @Test
    void employeeCanChangeOnlyTheirOwnPassword() throws Exception {
        User employee = createUser("employee", "employee-password", User.Role.EMPLOYEE, true);
        String token = login("employee", "employee-password");

        mockMvc.perform(put("/api/users/me/password")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"currentPassword":"employee-password","newPassword":"new-employee-password"}
                                """))
                .andExpect(status().isNoContent());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"employee","password":"new-employee-password"}
                                """))
                .andExpect(status().isOk());
        assertNotNull(employee.getUserId());
    }

    private User createUser(String username, String password, User.Role role, boolean active) {
        User user = new User();
        user.setUsername(username);
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setRole(role);
        user.setActive(active);
        return userRepository.saveAndFlush(user);
    }

    private Department createDepartment(String name) {
        Department department = new Department();
        department.setDepartmentName(name);
        return departmentRepository.saveAndFlush(department);
    }

    private Employee createEmployee(User user, Department department, String fullName, String email) {
        Employee employee = new Employee();
        employee.setUser(user);
        employee.setDepartment(department);
        employee.setFullName(fullName);
        employee.setEmail(email);
        return employeeRepository.saveAndFlush(employee);
    }

    private String login(String username, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"%s","password":"%s"}
                                """.formatted(username, password)))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString())
                .get("accessToken").asText();
    }
}
