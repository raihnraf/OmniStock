package com.omnistock.procurement;

import com.omnistock.shared.domain.Role;
import com.omnistock.shared.domain.User;
import com.omnistock.shared.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class SupplierIntegrationTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16")
            .withDatabaseName("omnistock_test")
            .withUsername("test")
            .withPassword("test");

    @Container
    static GenericContainer<?> redis = new GenericContainer<>("redis:7.4-alpine")
            .withExposedPorts(6379);

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.data.redis.host", redis::getHost);
        registry.add("spring.data.redis.port", () -> redis.getMappedPort(6379));
    }

    @Autowired
    private RestClient.Builder restClientBuilder;

    @Autowired
    private UserRepository userRepository;

    @LocalServerPort
    private int port;

    private String accessToken;

    private RestClient restClient() {
        return restClientBuilder.baseUrl("http://localhost:" + port).build();
    }

    @BeforeEach
    @Transactional
    void setUp() {
        // Signup user (gets STAFF role by default)
        restClient().post()
                .uri("/api/auth/signup")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of(
                        "email", "supplier-test@example.com",
                        "password", "password123",
                        "fullName", "Supplier Test Admin"
                ))
                .retrieve()
                .toBodilessEntity();

        // Grant ADMIN role via repository
        User user = userRepository.findByEmail("supplier-test@example.com").orElseThrow();
        user.setRoles(java.util.Set.of(Role.ADMIN));
        userRepository.save(user);

        // Login to get access token
        @SuppressWarnings("unchecked")
        Map<String, Object> loginBody = restClient().post()
                .uri("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of(
                        "email", "supplier-test@example.com",
                        "password", "password123"
                ))
                .retrieve()
                .body(Map.class);
        accessToken = (String) loginBody.get("accessToken");
    }

    @Test
    void createAndListSupplier() {
        RestClient client = restClient();

        // Create supplier
        Map<String, Object> supplierRequest = Map.of(
                "code", "SUPP-001",
                "name", "Fresh Produce Co.",
                "contactPerson", "John Doe",
                "email", "john@freshproduce.com",
                "phone", "081234567890",
                "address", "456 Market Street, Jakarta",
                "leadTimeDays", 3,
                "paymentTerms", "NET 30"
        );
        var createResponse = client.post()
                .uri("/api/suppliers")
                .contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + accessToken)
                .body(supplierRequest)
                .retrieve()
                .toEntity(Map.class);
        assertThat(createResponse.getStatusCode().is2xxSuccessful()).isTrue();
        Map<String, Object> createdSupplier = createResponse.getBody();
        assertThat(createdSupplier).containsKey("id");
        assertThat(createdSupplier.get("name")).isEqualTo("Fresh Produce Co.");
        assertThat(createdSupplier.get("code")).isEqualTo("SUPP-001");

        // List suppliers
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> suppliers = client.get()
                .uri("/api/suppliers")
                .header("Authorization", "Bearer " + accessToken)
                .retrieve()
                .body(List.class);
        assertThat(suppliers).isNotEmpty();
        assertThat(suppliers.stream().anyMatch(s -> "Fresh Produce Co.".equals(s.get("name")))).isTrue();
    }

    @Test
    void getSupplierDetail() {
        RestClient client = restClient();

        // Create supplier first
        Map<String, Object> supplierRequest = Map.of(
                "code", "SUPP-002",
                "name", "Dairy Fresh Ltd.",
                "contactPerson", "Jane Smith",
                "email", "jane@dairyfresh.com",
                "phone", "081987654321",
                "address", "789 Dairy Lane, Bandung",
                "leadTimeDays", 2,
                "paymentTerms", "NET 15"
        );
        @SuppressWarnings("unchecked")
        Map<String, Object> createdSupplier = client.post()
                .uri("/api/suppliers")
                .contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + accessToken)
                .body(supplierRequest)
                .retrieve()
                .body(Map.class);
        String supplierId = (String) createdSupplier.get("id");

        // Get supplier detail
        @SuppressWarnings("unchecked")
        Map<String, Object> fetchedSupplier = client.get()
                .uri("/api/suppliers/{id}", supplierId)
                .header("Authorization", "Bearer " + accessToken)
                .retrieve()
                .body(Map.class);
        assertThat(fetchedSupplier.get("name")).isEqualTo("Dairy Fresh Ltd.");
        assertThat(fetchedSupplier.get("code")).isEqualTo("SUPP-002");
        assertThat(fetchedSupplier.get("contactPerson")).isEqualTo("Jane Smith");
    }
}
