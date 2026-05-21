package com.omnistock.inventory;

import com.omnistock.shared.domain.Outlet;
import com.omnistock.shared.domain.OutletType;
import com.omnistock.shared.domain.Role;
import com.omnistock.shared.domain.User;
import com.omnistock.shared.repository.OutletRepository;
import com.omnistock.shared.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class NegativeStockPreventionTest {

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
    private UserRepository userRepository;

    @Autowired
    private OutletRepository outletRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @LocalServerPort
    private int port;

    private String accessToken;
    private String outletId;
    private String itemId;

    private RestClient restClient() {
        return RestClient.create("http://localhost:" + port);
    }

    @BeforeEach
    void setUp() {
        Outlet outlet = new Outlet(OutletType.RESTAURANT, "Test Outlet", "TEST-" + UUID.randomUUID().toString().substring(0, 8));
        outlet.setAddress("123 Test Street");
        outletRepository.save(outlet);
        outletId = outlet.getId().toString();

        User user = new User("negstock-" + UUID.randomUUID() + "@example.com",
                passwordEncoder.encode("password123"), "Neg Stock Admin");
        user.setRoles(Set.of(Role.ADMIN));
        user.setOutlets(Set.of(outlet));
        userRepository.save(user);

        @SuppressWarnings("unchecked")
        Map<String, Object> loginBody = restClient().post()
                .uri("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("email", user.getEmail(), "password", "password123"))
                .retrieve()
                .body(Map.class);
        accessToken = (String) loginBody.get("accessToken");

        @SuppressWarnings("unchecked")
        Map<String, Object> itemBody = restClient().post()
                .uri(uriBuilder -> uriBuilder.path("/api/inventory/items")
                        .queryParam("outletId", outletId).build())
                .contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + accessToken)
                .body(Map.of(
                        "category", "RAW_MATERIAL",
                        "name", "Negative Stock Test Item",
                        "code", "NEG-" + UUID.randomUUID().toString().substring(0, 8),
                        "description", "Test item",
                        "baseUnit", "kg"
                ))
                .retrieve()
                .body(Map.class);
        itemId = (String) itemBody.get("id");

        // Seed initial stock: 10
        restClient().post()
                .uri("/api/inventory/items/{itemId}/movements", itemId)
                .contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + accessToken)
                .body(Map.of(
                        "movementType", "STOCK_IN",
                        "quantity", 10,
                        "unitCost", 50000
                ))
                .retrieve()
                .toBodilessEntity();
    }

    @Test
    void stockOut_exceedingBalance_fails() {
        assertThatThrownBy(() ->
                restClient().post()
                        .uri("/api/inventory/items/{itemId}/movements", itemId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + accessToken)
                        .body(Map.of(
                                "movementType", "STOCK_OUT",
                                "quantity", 15,
                                "reason", "Negative stock test"
                        ))
                        .retrieve()
                        .toBodilessEntity()
        ).isInstanceOf(HttpClientErrorException.BadRequest.class)
                .satisfies(e -> {
                    String body = ((HttpClientErrorException.BadRequest) e).getResponseBodyAsString();
                    assertThat(body).contains("Insufficient stock");
                });
    }

    @Test
    void stockOut_exactlyBalance_succeeds() {
        var response = restClient().post()
                .uri("/api/inventory/items/{itemId}/movements", itemId)
                .contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + accessToken)
                .body(Map.of(
                        "movementType", "STOCK_OUT",
                        "quantity", 10,
                        "reason", "Exact balance test"
                ))
                .retrieve()
                .toBodilessEntity();

        assertThat(response.getStatusCode().value()).isEqualTo(201);
    }

    @Test
    void stockOut_belowBalance_succeeds() {
        var response = restClient().post()
                .uri("/api/inventory/items/{itemId}/movements", itemId)
                .contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + accessToken)
                .body(Map.of(
                        "movementType", "STOCK_OUT",
                        "quantity", 5,
                        "reason", "Below balance test"
                ))
                .retrieve()
                .toBodilessEntity();

        assertThat(response.getStatusCode().value()).isEqualTo(201);
    }

    @Test
    void waste_exceedingBalance_fails() {
        assertThatThrownBy(() ->
                restClient().post()
                        .uri("/api/inventory/items/{itemId}/movements", itemId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + accessToken)
                        .body(Map.of(
                                "movementType", "WASTE",
                                "quantity", 15,
                                "reason", "Waste negative stock test"
                        ))
                        .retrieve()
                        .toBodilessEntity()
        ).isInstanceOf(HttpClientErrorException.BadRequest.class)
                .satisfies(e -> {
                    String body = ((HttpClientErrorException.BadRequest) e).getResponseBodyAsString();
                    assertThat(body).contains("Insufficient stock");
                });
    }
}
