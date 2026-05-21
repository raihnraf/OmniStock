package com.omnistock.inventory;

import com.omnistock.inventory.domain.TransferStatus;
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
class TransferWorkflowTest {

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
    private String outletAId;
    private String outletBId;
    private String itemId;

    private RestClient restClient() {
        return RestClient.create("http://localhost:" + port);
    }

    @BeforeEach
    void setUp() {
        Outlet outletA = new Outlet(OutletType.RESTAURANT, "Restaurant", "REST-" + UUID.randomUUID().toString().substring(0, 8));
        outletA.setAddress("Restaurant Address");
        outletRepository.save(outletA);
        outletAId = outletA.getId().toString();

        Outlet outletB = new Outlet(OutletType.WAREHOUSE, "Warehouse", "WH-" + UUID.randomUUID().toString().substring(0, 8));
        outletB.setAddress("Warehouse Address");
        outletRepository.save(outletB);
        outletBId = outletB.getId().toString();

        User user = new User("xfer-" + UUID.randomUUID() + "@example.com",
                passwordEncoder.encode("password123"), "Transfer Admin");
        user.setRoles(Set.of(Role.ADMIN));
        user.setOutlets(Set.of(outletA, outletB));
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
                        .queryParam("outletId", outletAId).build())
                .contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + accessToken)
                .body(Map.of(
                        "category", "RAW_MATERIAL",
                        "name", "Transfer Item",
                        "code", "TF-" + UUID.randomUUID().toString().substring(0, 8),
                        "description", "Item for transfer testing",
                        "baseUnit", "kg"
                ))
                .retrieve()
                .body(Map.class);
        itemId = (String) itemBody.get("id");

        // Stock in 50 units at outlet A
        restClient().post()
                .uri("/api/inventory/items/{itemId}/movements", itemId)
                .contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + accessToken)
                .body(Map.of(
                        "movementType", "STOCK_IN",
                        "quantity", 50,
                        "unitCost", 10000
                ))
                .retrieve()
                .toBodilessEntity();
    }

    @Test
    void fullTransferWorkflow_statusTransitionsCorrectly() {
        RestClient client = restClient();

        // 1. Create transfer from outlet A to outlet B
        @SuppressWarnings("unchecked")
        Map<String, Object> transferBody = client.post()
                .uri(uriBuilder -> uriBuilder.path("/api/inventory/transfers")
                        .queryParam("sourceOutletId", outletAId).build())
                .contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + accessToken)
                .body(Map.of(
                        "destinationOutletId", outletBId,
                        "notes", "Test transfer",
                        "lineItems", List.of(Map.of(
                                "itemId", itemId,
                                "quantity", 10
                        ))
                ))
                .retrieve()
                .body(Map.class);

        String transferId = (String) transferBody.get("id");
        assertThat(transferBody.get("status")).isEqualTo(TransferStatus.PENDING.toString());
        assertThat(transferBody.get("sourceOutletName")).isNotNull();
        assertThat(transferBody.get("destinationOutletName")).isNotNull();

        // 2. Verify balance at A is still 50 (not yet dispatched)
        @SuppressWarnings("unchecked")
        Map<String, Object> balanceBeforeDispatch = client.get()
                .uri("/api/inventory/items/{itemId}/balance", itemId)
                .header("Authorization", "Bearer " + accessToken)
                .retrieve()
                .body(Map.class);
        assertThat(new BigDecimal(balanceBeforeDispatch.get("balance").toString()))
                .isEqualByComparingTo("50");

        // 3. Dispatch the transfer
        @SuppressWarnings("unchecked")
        Map<String, Object> dispatchedTransfer = client.put()
                .uri("/api/inventory/transfers/{id}/dispatch", transferId)
                .header("Authorization", "Bearer " + accessToken)
                .retrieve()
                .body(Map.class);
        assertThat(dispatchedTransfer.get("status")).isEqualTo(TransferStatus.DISPATCHED.toString());

        // 4. Verify balance at A decreased by 10
        @SuppressWarnings("unchecked")
        Map<String, Object> balanceAfterDispatch = client.get()
                .uri("/api/inventory/items/{itemId}/balance", itemId)
                .header("Authorization", "Bearer " + accessToken)
                .retrieve()
                .body(Map.class);
        assertThat(new BigDecimal(balanceAfterDispatch.get("balance").toString()))
                .isEqualByComparingTo("40");

        // 5. Get line item IDs
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> lineItems = client.get()
                .uri("/api/inventory/transfers/{id}/line-items", transferId)
                .header("Authorization", "Bearer " + accessToken)
                .retrieve()
                .body(List.class);
        assertThat(lineItems).hasSize(1);
        String lineItemId = (String) lineItems.get(0).get("id");

        // 6. Receive the transfer
        @SuppressWarnings("unchecked")
        Map<String, Object> receivedTransfer = client.put()
                .uri("/api/inventory/transfers/{id}/receive", transferId)
                .contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + accessToken)
                .body(List.of(lineItemId))
                .retrieve()
                .body(Map.class);
        assertThat(receivedTransfer.get("status")).isEqualTo(TransferStatus.RECEIVED.toString());

        // 7. Verify final transfer state
        @SuppressWarnings("unchecked")
        Map<String, Object> finalTransfer = client.get()
                .uri("/api/inventory/transfers/{id}", transferId)
                .header("Authorization", "Bearer " + accessToken)
                .retrieve()
                .body(Map.class);
        assertThat(finalTransfer.get("status")).isEqualTo(TransferStatus.RECEIVED.toString());
    }
}
