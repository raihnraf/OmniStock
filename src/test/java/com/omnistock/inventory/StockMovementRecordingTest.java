package com.omnistock.inventory;

import com.omnistock.inventory.domain.MovementType;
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
import org.springframework.web.client.RestClient;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class StockMovementRecordingTest {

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

    private RestClient restClient() {
        return RestClient.create("http://localhost:" + port);
    }

    @BeforeEach
    void setUp() {
        // Create outlet first
        Outlet outlet = new Outlet(OutletType.RESTAURANT, "Test Outlet", "TEST-" + UUID.randomUUID().toString().substring(0, 8));
        outlet.setAddress("123 Test Street");
        outletRepository.save(outlet);
        outletId = outlet.getId().toString();

        // Create admin user associated with the outlet
        User user = new User("stock-test-" + UUID.randomUUID() + "@example.com",
                passwordEncoder.encode("password123"), "Stock Test Admin");
        user.setRoles(Set.of(Role.ADMIN));
        user.setOutlets(Set.of(outlet));
        userRepository.save(user);

        // Login
        @SuppressWarnings("unchecked")
        Map<String, Object> loginBody = restClient().post()
                .uri("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of(
                        "email", user.getEmail(),
                        "password", "password123"
                ))
                .retrieve()
                .body(Map.class);
        accessToken = (String) loginBody.get("accessToken");
    }

    @Test
    void recordStockIn_increasesBalance() {
        RestClient client = restClient();

        // Create item
        @SuppressWarnings("unchecked")
        Map<String, Object> itemBody = client.post()
                .uri(uriBuilder -> uriBuilder.path("/api/inventory/items")
                        .queryParam("outletId", outletId).build())
                .contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + accessToken)
                .body(Map.of(
                        "category", "RAW_MATERIAL",
                        "name", "Test Flour",
                        "code", "FLOUR-TEST",
                        "description", "Test flour",
                        "baseUnit", "kg"
                ))
                .retrieve()
                .body(Map.class);
        String itemId = (String) itemBody.get("id");

        // Initial balance should be zero
        @SuppressWarnings("unchecked")
        Map<String, Object> initialBalance = client.get()
                .uri("/api/inventory/items/{itemId}/balance", itemId)
                .header("Authorization", "Bearer " + accessToken)
                .retrieve()
                .body(Map.class);
        assertThat(new BigDecimal(initialBalance.get("balance").toString())).isZero();

        // Record STOCK_IN of 10 kg
        @SuppressWarnings("unchecked")
        Map<String, Object> movementRequest = Map.of(
                "movementType", "STOCK_IN",
                "quantity", 10.0,
                "unitCost", 5000.0
        );
        client.post()
                .uri("/api/inventory/items/{itemId}/movements", itemId)
                .contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + accessToken)
                .body(movementRequest)
                .retrieve()
                .toBodilessEntity();

        // Balance should now be 10 kg
        @SuppressWarnings("unchecked")
        Map<String, Object> afterStockInBalance = client.get()
                .uri("/api/inventory/items/{itemId}/balance", itemId)
                .header("Authorization", "Bearer " + accessToken)
                .retrieve()
                .body(Map.class);
        assertThat(new BigDecimal(afterStockInBalance.get("balance").toString()))
                .isEqualByComparingTo("10");

        // Record another STOCK_IN of 5 kg
        @SuppressWarnings("unchecked")
        Map<String, Object> secondRequest = Map.of(
                "movementType", "STOCK_IN",
                "quantity", 5.0,
                "unitCost", 5200.0
        );
        client.post()
                .uri("/api/inventory/items/{itemId}/movements", itemId)
                .contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + accessToken)
                .body(secondRequest)
                .retrieve()
                .toBodilessEntity();

        // Final balance should be 15 kg
        @SuppressWarnings("unchecked")
        Map<String, Object> finalBalance = client.get()
                .uri("/api/inventory/items/{itemId}/balance", itemId)
                .header("Authorization", "Bearer " + accessToken)
                .retrieve()
                .body(Map.class);
        assertThat(new BigDecimal(finalBalance.get("balance").toString()))
                .isEqualByComparingTo("15");
    }

    @Test
    void recordStockOut_decreasesBalance() {
        RestClient client = restClient();

        // Create item
        @SuppressWarnings("unchecked")
        Map<String, Object> itemBody = client.post()
                .uri(uriBuilder -> uriBuilder.path("/api/inventory/items")
                        .queryParam("outletId", outletId).build())
                .contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + accessToken)
                .body(Map.of(
                        "category", "RAW_MATERIAL",
                        "name", "Test Sugar",
                        "code", "SUGAR-TEST",
                        "description", "Test sugar",
                        "baseUnit", "kg"
                ))
                .retrieve()
                .body(Map.class);
        String itemId = (String) itemBody.get("id");

        // First, stock in 20 kg
        @SuppressWarnings("unchecked")
        Map<String, Object> stockInRequest = Map.of(
                "movementType", "STOCK_IN",
                "quantity", 20.0,
                "unitCost", 8000.0
        );
        client.post()
                .uri("/api/inventory/items/{itemId}/movements", itemId)
                .contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + accessToken)
                .body(stockInRequest)
                .retrieve()
                .toBodilessEntity();

        // Verify balance is 20 kg
        @SuppressWarnings("unchecked")
        Map<String, Object> balanceBefore = client.get()
                .uri("/api/inventory/items/{itemId}/balance", itemId)
                .header("Authorization", "Bearer " + accessToken)
                .retrieve()
                .body(Map.class);
        assertThat(new BigDecimal(balanceBefore.get("balance").toString()))
                .isEqualByComparingTo("20");

        // Record STOCK_OUT of 7 kg
        @SuppressWarnings("unchecked")
        Map<String, Object> stockOutRequest = Map.of(
                "movementType", "STOCK_OUT",
                "quantity", 7.0,
                "reason", "Used for cooking"
        );
        client.post()
                .uri("/api/inventory/items/{itemId}/movements", itemId)
                .contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + accessToken)
                .body(stockOutRequest)
                .retrieve()
                .toBodilessEntity();

        // Balance should now be 13 kg
        @SuppressWarnings("unchecked")
        Map<String, Object> balanceAfter = client.get()
                .uri("/api/inventory/items/{itemId}/balance", itemId)
                .header("Authorization", "Bearer " + accessToken)
                .retrieve()
                .body(Map.class);
        assertThat(new BigDecimal(balanceAfter.get("balance").toString()))
                .isEqualByComparingTo("13");

        // Record another STOCK_OUT of 3 kg
        @SuppressWarnings("unchecked")
        Map<String, Object> secondStockOutRequest = Map.of(
                "movementType", "STOCK_OUT",
                "quantity", 3.0,
                "reason", "Used for baking"
        );
        client.post()
                .uri("/api/inventory/items/{itemId}/movements", itemId)
                .contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + accessToken)
                .body(secondStockOutRequest)
                .retrieve()
                .toBodilessEntity();

        // Final balance should be 10 kg
        @SuppressWarnings("unchecked")
        Map<String, Object> finalBalance = client.get()
                .uri("/api/inventory/items/{itemId}/balance", itemId)
                .header("Authorization", "Bearer " + accessToken)
                .retrieve()
                .body(Map.class);
        assertThat(new BigDecimal(finalBalance.get("balance").toString()))
                .isEqualByComparingTo("10");
    }

    @Test
    void getMovementHistory_returnsAllMovements() {
        RestClient client = restClient();

        // Create item
        @SuppressWarnings("unchecked")
        Map<String, Object> itemBody = client.post()
                .uri(uriBuilder -> uriBuilder.path("/api/inventory/items")
                        .queryParam("outletId", outletId).build())
                .contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + accessToken)
                .body(Map.of(
                        "category", "RAW_MATERIAL",
                        "name", "Test Oil",
                        "code", "OIL-TEST",
                        "description", "Test oil",
                        "baseUnit", "liter"
                ))
                .retrieve()
                .body(Map.class);
        String itemId = (String) itemBody.get("id");

        // Record multiple movements
        @SuppressWarnings("unchecked")
        Map<String, Object> stockInRequest = Map.of(
                "movementType", "STOCK_IN",
                "quantity", 50.0,
                "unitCost", 15000.0
        );
        client.post()
                .uri("/api/inventory/items/{itemId}/movements", itemId)
                .contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + accessToken)
                .body(stockInRequest)
                .retrieve()
                .toBodilessEntity();

        @SuppressWarnings("unchecked")
        Map<String, Object> stockOutRequest = Map.of(
                "movementType", "STOCK_OUT",
                "quantity", 10.0,
                "reason", "Daily usage"
        );
        client.post()
                .uri("/api/inventory/items/{itemId}/movements", itemId)
                .contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + accessToken)
                .body(stockOutRequest)
                .retrieve()
                .toBodilessEntity();

        @SuppressWarnings("unchecked")
        Map<String, Object> wasteRequest = Map.of(
                "movementType", "WASTE",
                "quantity", 2.0,
                "reason", "Spoiled"
        );
        client.post()
                .uri("/api/inventory/items/{itemId}/movements", itemId)
                .contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + accessToken)
                .body(wasteRequest)
                .retrieve()
                .toBodilessEntity();

        // Get movement history
        @SuppressWarnings("unchecked")
        Map<String, Object> page = client.get()
                .uri("/api/inventory/items/{itemId}/movements", itemId)
                .header("Authorization", "Bearer " + accessToken)
                .retrieve()
                .body(Map.class);

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> history = (List<Map<String, Object>>) page.get("content");

        assertThat(history).hasSize(3);
        assertThat(history.get(0).get("movementType")).isEqualTo(MovementType.WASTE.toString());
        assertThat(history.get(1).get("movementType")).isEqualTo(MovementType.STOCK_OUT.toString());
        assertThat(history.get(2).get("movementType")).isEqualTo(MovementType.STOCK_IN.toString());
    }

    @Test
    void stockInWithoutUnitCost_fails() {
        RestClient client = restClient();

        // Create item
        @SuppressWarnings("unchecked")
        Map<String, Object> itemBody = client.post()
                .uri(uriBuilder -> uriBuilder.path("/api/inventory/items")
                        .queryParam("outletId", outletId).build())
                .contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + accessToken)
                .body(Map.of(
                        "category", "RAW_MATERIAL",
                        "name", "Test Salt",
                        "code", "SALT-TEST",
                        "description", "Test salt",
                        "baseUnit", "kg"
                ))
                .retrieve()
                .body(Map.class);
        String itemId = (String) itemBody.get("id");

        // Try to record STOCK_IN without unitCost
        @SuppressWarnings("unchecked")
        Map<String, Object> request = Map.of(
                "movementType", "STOCK_IN",
                "quantity", 10.0
        );

        try {
            client.post()
                    .uri("/api/inventory/items/{itemId}/movements", itemId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("Authorization", "Bearer " + accessToken)
                    .body(request)
                    .retrieve()
                    .toBodilessEntity();
            assertThat(false).as("Expected 400 for STOCK_IN without unitCost").isTrue();
        } catch (org.springframework.web.client.HttpClientErrorException.BadRequest e) {
            assertThat(e.getResponseBodyAsString()).contains("Unit cost is required");
        }
    }

    @Test
    void zeroQuantity_fails() {
        RestClient client = restClient();

        // Create item
        @SuppressWarnings("unchecked")
        Map<String, Object> itemBody = client.post()
                .uri(uriBuilder -> uriBuilder.path("/api/inventory/items")
                        .queryParam("outletId", outletId).build())
                .contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + accessToken)
                .body(Map.of(
                        "category", "RAW_MATERIAL",
                        "name", "Test Pepper",
                        "code", "PEPPER-TEST",
                        "description", "Test pepper",
                        "baseUnit", "kg"
                ))
                .retrieve()
                .body(Map.class);
        String itemId = (String) itemBody.get("id");

        // Try to record movement with zero quantity
        @SuppressWarnings("unchecked")
        Map<String, Object> request = Map.of(
                "movementType", "STOCK_IN",
                "quantity", 0.0,
                "unitCost", 50000.0
        );

        try {
            client.post()
                    .uri("/api/inventory/items/{itemId}/movements", itemId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("Authorization", "Bearer " + accessToken)
                    .body(request)
                    .retrieve()
                    .toBodilessEntity();
            assertThat(false).as("Expected 400 for zero quantity").isTrue();
        } catch (org.springframework.web.client.HttpClientErrorException.BadRequest e) {
            assertThat(e.getResponseBodyAsString()).contains("Quantity must be positive");
        }
    }
}
