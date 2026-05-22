package com.omnistock.procurement;

import com.omnistock.inventory.domain.StockMovement;
import com.omnistock.inventory.repository.StockMovementRepository;
import com.omnistock.inventory.service.StockBalanceService;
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
import org.springframework.data.redis.core.RedisTemplate;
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
class GoodsReceiptStockInTest {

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

    @Autowired
    private StockMovementRepository stockMovementRepository;

    @Autowired
    private StockBalanceService stockBalanceService;

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    @LocalServerPort
    private int port;

    private String accessToken;
    private String outletId;

    private RestClient restClient() {
        return RestClient.create("http://localhost:" + port);
    }

    @BeforeEach
    void setUp() {
        redisTemplate.getConnectionFactory().getConnection().serverCommands().flushDb();

        Outlet outlet = new Outlet(OutletType.RESTAURANT, "GR Test Outlet", "GR-" + UUID.randomUUID().toString().substring(0, 8));
        outlet.setAddress("123 GR Test Street");
        outletRepository.save(outlet);
        outletId = outlet.getId().toString();

        User user = new User("gr-" + UUID.randomUUID() + "@example.com",
                passwordEncoder.encode("password123"), "GR Admin");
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
    }

    @Test
    void goodsReceipt_createsStockInMovement() throws InterruptedException {
        RestClient client = restClient();

        // 1. Create supplier
        @SuppressWarnings("unchecked")
        Map<String, Object> supplierBody = client.post()
                .uri("/api/suppliers")
                .contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + accessToken)
                .body(Map.of(
                        "code", "GRS-" + UUID.randomUUID().toString().substring(0, 8),
                        "name", "Test Supplier"
                ))
                .retrieve()
                .body(Map.class);
        String supplierId = (String) supplierBody.get("id");

        // 2. Create item in outlet
        @SuppressWarnings("unchecked")
        Map<String, Object> itemBody = client.post()
                .uri(uriBuilder -> uriBuilder.path("/api/inventory/items")
                        .queryParam("outletId", outletId).build())
                .contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + accessToken)
                .body(Map.of(
                        "category", "RAW_MATERIAL",
                        "name", "GR Test Flour",
                        "code", "GRF-" + UUID.randomUUID().toString().substring(0, 8),
                        "description", "Goods receipt test item",
                        "baseUnit", "kg"
                ))
                .retrieve()
                .body(Map.class);
        String itemId = (String) itemBody.get("id");

        // 3. Map item to supplier
        client.post()
                .uri("/api/suppliers/{supplierId}/items", supplierId)
                .contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + accessToken)
                .body(Map.of(
                        "itemId", itemId,
                        "supplierId", supplierId,
                        "price", 10000,
                        "purchaseUnit", "kg"
                ))
                .retrieve()
                .toBodilessEntity();

        // 4. Create direct PO
        @SuppressWarnings("unchecked")
        Map<String, Object> poBody = client.post()
                .uri("/api/purchase-orders")
                .contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + accessToken)
                .body(Map.of(
                        "outletId", outletId,
                        "supplierId", supplierId,
                        "notes", "GR test PO",
                        "lineItems", List.of(Map.of(
                                "itemId", itemId,
                                "orderedQuantity", 25,
                                "agreedUnitPrice", 10000,
                                "purchaseUnit", "kg"
                        ))
                ))
                .retrieve()
                .body(Map.class);
        String poId = (String) poBody.get("id");

        // 5. Issue the PO
        client.post()
                .uri("/api/purchase-orders/{id}/issue", poId)
                .header("Authorization", "Bearer " + accessToken)
                .retrieve()
                .toBodilessEntity();

        // 6. Get PO line item ID
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> poLineItems = client.get()
                .uri("/api/purchase-orders/{id}/line-items", poId)
                .header("Authorization", "Bearer " + accessToken)
                .retrieve()
                .body(List.class);
        assertThat(poLineItems).hasSize(1);
        String poLineItemId = (String) poLineItems.get(0).get("id");

        // 7. Receive goods
        @SuppressWarnings("unchecked")
        Map<String, Object> grBody = client.post()
                .uri("/api/goods-receipts")
                .contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + accessToken)
                .body(Map.of(
                        "purchaseOrderId", poId,
                        "notes", "GR test receiving",
                        "lineItems", List.of(Map.of(
                                "poLineItemId", poLineItemId,
                                "itemId", itemId,
                                "actualQuantity", 20,
                                "actualUnitCost", 10000
                        ))
                ))
                .retrieve()
                .body(Map.class);
        assertThat(grBody).as("GR response must not be null").isNotNull();
        assertThat(grBody.get("id")).as("GR response must have id").isNotNull();
        assertThat(grBody.get("grNumber")).as("GR response must have grNumber").isNotNull();

        // 8. Wait for AFTER_COMMIT event listener to persist the STOCK_IN movement, then verify
        Thread.sleep(500);

        UUID itemUuid = UUID.fromString(itemId);
        UUID outletUuid = UUID.fromString(outletId);

        // 8a. Verify movement was persisted directly via repository
        List<StockMovement> movements = stockMovementRepository
                .findByItemIdAndOutletIdAndMovementTypeOrderByCreatedAtDesc(
                        itemUuid, outletUuid, com.omnistock.inventory.domain.MovementType.STOCK_IN);
        assertThat(movements).as("STOCK_IN movement should be persisted").hasSize(1);
        StockMovement movement = movements.get(0);
        assertThat(movement.getOutlet().getId()).as("Movement outlet must match").isEqualTo(outletUuid);
        assertThat(movement.getItem().getId()).as("Movement item must match").isEqualTo(itemUuid);
        assertThat(movement.getQuantity()).as("STOCK_IN quantity must be +20").isEqualByComparingTo("20");

        // 8b. Verify repository SUM query returns 20
        BigDecimal sumFromRepo = stockMovementRepository.sumQuantityByItemIdAndOutletId(itemUuid, outletUuid);
        assertThat(sumFromRepo).as("SUM query must return 20").isEqualByComparingTo("20");

        // 8c. Verify StockBalanceService caches balance in Redis
        redisTemplate.delete("stock:balance:" + itemId + ":" + outletId);
        BigDecimal directBalance = stockBalanceService.getBalance(itemUuid, outletUuid);
        assertThat(directBalance).as("Direct getBalance must return 20").isEqualByComparingTo("20");

        Object cached = redisTemplate.opsForValue().get("stock:balance:" + itemId + ":" + outletId);
        assertThat(cached).as("Cache should have balance value after getBalance").isNotNull();
        assertThat(new BigDecimal(cached.toString())).as("Cached balance must be 20").isEqualByComparingTo("20");

        // 9. Verify balance via REST API
        BigDecimal finalBalance = pollBalance(itemId, BigDecimal.valueOf(20));
        assertThat(finalBalance).isEqualByComparingTo("20");

        // 10. Verify movement history includes the STOCK_IN from goods receipt
        @SuppressWarnings("unchecked")
        Map<String, Object> movementPage = client.get()
                .uri("/api/inventory/items/{itemId}/movements", itemId)
                .header("Authorization", "Bearer " + accessToken)
                .retrieve()
                .body(Map.class);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> movementHistory = (List<Map<String, Object>>) movementPage.get("content");
        assertThat(movementHistory).isNotEmpty();
        boolean hasGoodsReceiptMovement = movementHistory.stream().anyMatch(m ->
                "STOCK_IN".equals(String.valueOf(m.get("movementType"))) &&
                "GOODS_RECEIPT".equals(String.valueOf(m.get("referenceType")))
        );
        assertThat(hasGoodsReceiptMovement)
                .as("Movement history must contain STOCK_IN with GOODS_RECEIPT referenceType")
                .isTrue();
    }

    private BigDecimal pollBalance(String itemId, BigDecimal expected) throws InterruptedException {
        BigDecimal balance = BigDecimal.ZERO;
        for (int i = 0; i < 30; i++) {
            @SuppressWarnings("unchecked")
            Map<String, Object> balanceResp = restClient().get()
                    .uri("/api/inventory/items/{itemId}/balance", itemId)
                    .header("Authorization", "Bearer " + accessToken)
                    .retrieve()
                    .body(Map.class);
            balance = new BigDecimal(balanceResp.get("balance").toString());
            if (balance.compareTo(expected) >= 0) {
                return balance;
            }
            Thread.sleep(200);
        }
        return balance;
    }
}
