package com.omnistock;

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
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class DtoValidationTest {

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

    @Autowired private UserRepository userRepository;
    @Autowired private OutletRepository outletRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    @LocalServerPort
    private int port;

    private RestClient restClient;
    private String accessToken;
    private String outletId;
    private String itemId;

    @BeforeEach
    void setUp() {
        restClient = RestClient.create("http://localhost:" + port);

        Outlet outlet = new Outlet(OutletType.RESTAURANT, "DTO Valid Outlet",
                "DTV-" + UUID.randomUUID().toString().substring(0, 8));
        outlet.setAddress("123 Test Street");
        outletRepository.save(outlet);
        outletId = outlet.getId().toString();

        User user = new User("dtoval-" + UUID.randomUUID() + "@example.com",
                passwordEncoder.encode("password123"), "DTO Valid User");
        user.setRoles(Set.of(Role.ADMIN));
        user.setOutlets(Set.of(outlet));
        userRepository.save(user);

        @SuppressWarnings("unchecked")
        Map<String, Object> loginBody = restClient.post()
                .uri("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("email", user.getEmail(), "password", "password123"))
                .retrieve()
                .body(Map.class);
        accessToken = (String) loginBody.get("accessToken");

        @SuppressWarnings("unchecked")
        Map<String, Object> itemBody = restClient.post()
                .uri(uriBuilder -> uriBuilder.path("/api/inventory/items")
                        .queryParam("outletId", outletId).build())
                .contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + accessToken)
                .body(Map.of(
                        "category", "RAW_MATERIAL",
                        "name", "Validation Test Item",
                        "code", "VAL-" + UUID.randomUUID().toString().substring(0, 8),
                        "description", "Test item for validation",
                        "baseUnit", "kg"
                ))
                .retrieve()
                .body(Map.class);
        itemId = (String) itemBody.get("id");
    }

    @Test
    void stockMovementValidation() {
        // negative quantity → 400
        assertThatThrownBy(() ->
                restClient.post()
                        .uri("/api/inventory/items/{itemId}/movements", itemId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + accessToken)
                        .body(Map.of("movementType", "STOCK_IN", "quantity", -5, "unitCost", 50000))
                        .retrieve()
                        .toBodilessEntity()
        ).isInstanceOf(HttpClientErrorException.BadRequest.class)
                .satisfies(e -> {
                    String body = ((HttpClientErrorException.BadRequest) e).getResponseBodyAsString();
                    assertThat(body).contains("fieldErrors");
                    assertThat(body).contains("quantity");
                    assertThat(body).contains("Quantity must be positive");
                });

        // zero quantity → 400
        assertThatThrownBy(() ->
                restClient.post()
                        .uri("/api/inventory/items/{itemId}/movements", itemId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + accessToken)
                        .body(Map.of("movementType", "STOCK_IN", "quantity", 0, "unitCost", 50000))
                        .retrieve()
                        .toBodilessEntity()
        ).isInstanceOf(HttpClientErrorException.BadRequest.class)
                .satisfies(e -> {
                    String body = ((HttpClientErrorException.BadRequest) e).getResponseBodyAsString();
                    assertThat(body).contains("fieldErrors");
                    assertThat(body).contains("quantity");
                    assertThat(body).contains("Quantity must be positive");
                });
    }

    @Test
    void transferValidation() {
        // empty lineItems → 400
        assertThatThrownBy(() ->
                restClient.post()
                        .uri(uriBuilder -> uriBuilder.path("/api/inventory/transfers")
                                .queryParam("sourceOutletId", outletId).build())
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + accessToken)
                        .body(Map.of(
                                "destinationOutletId", outletId,
                                "lineItems", List.of()
                        ))
                        .retrieve()
                        .toBodilessEntity()
        ).isInstanceOf(HttpClientErrorException.BadRequest.class)
                .satisfies(e -> {
                    String body = ((HttpClientErrorException.BadRequest) e).getResponseBodyAsString();
                    assertThat(body).contains("fieldErrors");
                    assertThat(body).contains("lineItems");
                    assertThat(body).contains("At least one line item is required");
                });

        // missing itemId in nested object → 400
        assertThatThrownBy(() ->
                restClient.post()
                        .uri(uriBuilder -> uriBuilder.path("/api/inventory/transfers")
                                .queryParam("sourceOutletId", outletId).build())
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + accessToken)
                        .body(Map.of(
                                "destinationOutletId", outletId,
                                "lineItems", List.of(Map.of("quantity", 10))
                        ))
                        .retrieve()
                        .toBodilessEntity()
        ).isInstanceOf(HttpClientErrorException.BadRequest.class)
                .satisfies(e -> {
                    String body = ((HttpClientErrorException.BadRequest) e).getResponseBodyAsString();
                    assertThat(body).contains("fieldErrors");
                    assertThat(body).contains("itemId");
                    assertThat(body).contains("Item ID is required");
                });

        // missing destinationOutletId → 400
        assertThatThrownBy(() ->
                restClient.post()
                        .uri(uriBuilder -> uriBuilder.path("/api/inventory/transfers")
                                .queryParam("sourceOutletId", outletId).build())
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + accessToken)
                        .body(Map.of(
                                "lineItems", List.of(Map.of("itemId", itemId, "quantity", 10))
                        ))
                        .retrieve()
                        .toBodilessEntity()
        ).isInstanceOf(HttpClientErrorException.BadRequest.class)
                .satisfies(e -> {
                    String body = ((HttpClientErrorException.BadRequest) e).getResponseBodyAsString();
                    assertThat(body).contains("fieldErrors");
                    assertThat(body).contains("destinationOutletId");
                    assertThat(body).contains("Destination outlet ID is required");
                });

        // null lineItems → 400
        Map<String, Object> nullBody = new java.util.HashMap<>();
        nullBody.put("destinationOutletId", outletId);
        nullBody.put("lineItems", null);

        assertThatThrownBy(() ->
                restClient.post()
                        .uri(uriBuilder -> uriBuilder.path("/api/inventory/transfers")
                                .queryParam("sourceOutletId", outletId).build())
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + accessToken)
                        .body(nullBody)
                        .retrieve()
                        .toBodilessEntity()
        ).isInstanceOf(HttpClientErrorException.BadRequest.class)
                .satisfies(e -> {
                    String bodyStr = ((HttpClientErrorException.BadRequest) e).getResponseBodyAsString();
                    assertThat(bodyStr).contains("fieldErrors");
                    assertThat(bodyStr).contains("lineItems");
                });
    }

    @Test
    void itemNameValidation() {
        // blank name → 400
        assertThatThrownBy(() ->
                restClient.post()
                        .uri(uriBuilder -> uriBuilder.path("/api/inventory/items")
                                .queryParam("outletId", outletId).build())
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + accessToken)
                        .body(Map.of(
                                "category", "RAW_MATERIAL",
                                "name", "",
                                "code", "BLANK-" + UUID.randomUUID().toString().substring(0, 8),
                                "baseUnit", "kg"
                        ))
                        .retrieve()
                        .toBodilessEntity()
        ).isInstanceOf(HttpClientErrorException.BadRequest.class)
                .satisfies(e -> {
                    String body = ((HttpClientErrorException.BadRequest) e).getResponseBodyAsString();
                    assertThat(body).contains("fieldErrors");
                    assertThat(body).contains("name");
                });
    }

    @Test
    void supplierEmailValidation() {
        // invalid email → 400
        assertThatThrownBy(() ->
                restClient.post()
                        .uri("/api/suppliers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + accessToken)
                        .body(Map.of(
                                "code", "SUP-" + UUID.randomUUID().toString().substring(0, 6),
                                "name", "Bad Email Supplier",
                                "email", "not-an-email",
                                "phone", "1234567890"
                        ))
                        .retrieve()
                        .toBodilessEntity()
        ).isInstanceOf(HttpClientErrorException.BadRequest.class)
                .satisfies(e -> {
                    String body = ((HttpClientErrorException.BadRequest) e).getResponseBodyAsString();
                    assertThat(body).contains("fieldErrors");
                    assertThat(body).contains("email");
                    assertThat(body).contains("Email must be valid");
                });
    }

    @Test
    void goodsReceiptNestedLineItemValidation() {
        // Setup: create supplier, map to item, create PO, issue it
        @SuppressWarnings("unchecked")
        Map<String, Object> supplierBody = restClient.post()
                .uri("/api/suppliers")
                .contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + accessToken)
                .body(Map.of(
                        "code", "DVAL-SUP-" + UUID.randomUUID().toString().substring(0, 6),
                        "name", "GR Validation Supplier"
                ))
                .retrieve()
                .body(Map.class);
        String supplierId = (String) supplierBody.get("id");

        restClient.post()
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

        @SuppressWarnings("unchecked")
        Map<String, Object> poBody = restClient.post()
                .uri("/api/purchase-orders")
                .contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + accessToken)
                .body(Map.of(
                        "outletId", outletId,
                        "supplierId", supplierId,
                        "lineItems", List.of(Map.of(
                                "itemId", itemId,
                                "orderedQuantity", 20,
                                "agreedUnitPrice", 10000,
                                "purchaseUnit", "kg"
                        ))
                ))
                .retrieve()
                .body(Map.class);
        String poId = (String) poBody.get("id");

        restClient.post()
                .uri("/api/purchase-orders/{id}/issue", poId)
                .header("Authorization", "Bearer " + accessToken)
                .retrieve()
                .toBodilessEntity();

        // missing nested itemId → 400
        assertThatThrownBy(() ->
                restClient.post()
                        .uri("/api/goods-receipts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + accessToken)
                        .body(Map.of(
                                "purchaseOrderId", poId,
                                "lineItems", List.of(Map.of(
                                        "poLineItemId", UUID.randomUUID().toString(),
                                        "actualQuantity", 10,
                                        "actualUnitCost", 10000
                                ))
                        ))
                        .retrieve()
                        .toBodilessEntity()
        ).isInstanceOf(HttpClientErrorException.BadRequest.class)
                .satisfies(e -> {
                    String body = ((HttpClientErrorException.BadRequest) e).getResponseBodyAsString();
                    assertThat(body).contains("fieldErrors");
                    assertThat(body).contains("itemId");
                });

        // actualQuantity zero → 400
        assertThatThrownBy(() ->
                restClient.post()
                        .uri("/api/goods-receipts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + accessToken)
                        .body(Map.of(
                                "purchaseOrderId", poId,
                                "lineItems", List.of(Map.of(
                                        "poLineItemId", UUID.randomUUID().toString(),
                                        "itemId", itemId,
                                        "actualQuantity", 0,
                                        "actualUnitCost", 10000
                                ))
                        ))
                        .retrieve()
                        .toBodilessEntity()
        ).isInstanceOf(HttpClientErrorException.BadRequest.class)
                .satisfies(e -> {
                    String body = ((HttpClientErrorException.BadRequest) e).getResponseBodyAsString();
                    assertThat(body).contains("fieldErrors");
                    assertThat(body).contains("actualQuantity");
                    assertThat(body).contains("Actual quantity must be positive");
                });

        // actualQuantity negative → 400
        assertThatThrownBy(() ->
                restClient.post()
                        .uri("/api/goods-receipts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + accessToken)
                        .body(Map.of(
                                "purchaseOrderId", poId,
                                "lineItems", List.of(Map.of(
                                        "poLineItemId", UUID.randomUUID().toString(),
                                        "itemId", itemId,
                                        "actualQuantity", -5,
                                        "actualUnitCost", 10000
                                ))
                        ))
                        .retrieve()
                        .toBodilessEntity()
        ).isInstanceOf(HttpClientErrorException.BadRequest.class)
                .satisfies(e -> {
                    String body = ((HttpClientErrorException.BadRequest) e).getResponseBodyAsString();
                    assertThat(body).contains("fieldErrors");
                    assertThat(body).contains("actualQuantity");
                    assertThat(body).contains("Actual quantity must be positive");
                });
    }

    @Test
    void purchaseRequestNestedLineItemValidation() {
        // Setup: create a second supplier
        @SuppressWarnings("unchecked")
        Map<String, Object> supplierBody = restClient.post()
                .uri("/api/suppliers")
                .contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + accessToken)
                .body(Map.of(
                        "code", "DVAL-PR-" + UUID.randomUUID().toString().substring(0, 6),
                        "name", "PR Validation Supplier"
                ))
                .retrieve()
                .body(Map.class);
        String supplierId = (String) supplierBody.get("id");

        // quantity zero → 400
        assertThatThrownBy(() ->
                restClient.post()
                        .uri("/api/purchase-requests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + accessToken)
                        .body(Map.of(
                                "outletId", outletId,
                                "preferredSupplierId", supplierId,
                                "lineItems", List.of(Map.of(
                                        "itemId", itemId,
                                        "requestedQuantity", 0,
                                        "purchaseUnit", "kg"
                                ))
                        ))
                        .retrieve()
                        .toBodilessEntity()
        ).isInstanceOf(HttpClientErrorException.BadRequest.class)
                .satisfies(e -> {
                    String body = ((HttpClientErrorException.BadRequest) e).getResponseBodyAsString();
                    assertThat(body).contains("fieldErrors");
                    assertThat(body).contains("requestedQuantity");
                    assertThat(body).contains("Requested quantity must be positive");
                });

        // quantity negative → 400
        assertThatThrownBy(() ->
                restClient.post()
                        .uri("/api/purchase-requests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + accessToken)
                        .body(Map.of(
                                "outletId", outletId,
                                "preferredSupplierId", supplierId,
                                "lineItems", List.of(Map.of(
                                        "itemId", itemId,
                                        "requestedQuantity", -3,
                                        "purchaseUnit", "kg"
                                ))
                        ))
                        .retrieve()
                        .toBodilessEntity()
        ).isInstanceOf(HttpClientErrorException.BadRequest.class)
                .satisfies(e -> {
                    String body = ((HttpClientErrorException.BadRequest) e).getResponseBodyAsString();
                    assertThat(body).contains("fieldErrors");
                    assertThat(body).contains("requestedQuantity");
                    assertThat(body).contains("Requested quantity must be positive");
                });

        // missing purchaseUnit → 400
        assertThatThrownBy(() ->
                restClient.post()
                        .uri("/api/purchase-requests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + accessToken)
                        .body(Map.of(
                                "outletId", outletId,
                                "preferredSupplierId", supplierId,
                                "lineItems", List.of(Map.of(
                                        "itemId", itemId,
                                        "requestedQuantity", 5
                                ))
                        ))
                        .retrieve()
                        .toBodilessEntity()
        ).isInstanceOf(HttpClientErrorException.BadRequest.class)
                .satisfies(e -> {
                    String body = ((HttpClientErrorException.BadRequest) e).getResponseBodyAsString();
                    assertThat(body).contains("fieldErrors");
                    assertThat(body).contains("purchaseUnit");
                    assertThat(body).contains("Purchase unit is required");
                });

        // missing itemId in nested → 400
        assertThatThrownBy(() ->
                restClient.post()
                        .uri("/api/purchase-requests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + accessToken)
                        .body(Map.of(
                                "outletId", outletId,
                                "preferredSupplierId", supplierId,
                                "lineItems", List.of(Map.of(
                                        "requestedQuantity", 5,
                                        "purchaseUnit", "kg"
                                ))
                        ))
                        .retrieve()
                        .toBodilessEntity()
        ).isInstanceOf(HttpClientErrorException.BadRequest.class)
                .satisfies(e -> {
                    String body = ((HttpClientErrorException.BadRequest) e).getResponseBodyAsString();
                    assertThat(body).contains("fieldErrors");
                    assertThat(body).contains("itemId");
                    assertThat(body).contains("Item ID is required");
                });
    }

    @Test
    void recipeNestedLineItemValidation() {
        // blank unit → 400
        assertThatThrownBy(() ->
                restClient.post()
                        .uri(uriBuilder -> uriBuilder.path("/api/costcontrol/recipes")
                                .queryParam("outletId", outletId).build())
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + accessToken)
                        .body(Map.of(
                                "name", "Validation Recipe",
                                "category", "APPETIZER",
                                "sellingPrice", 25000,
                                "yieldQuantity", 4,
                                "yieldUnit", "portions",
                                "lineItems", List.of(Map.of(
                                        "itemId", itemId,
                                        "quantity", 0.5,
                                        "unit", ""
                                ))
                        ))
                        .retrieve()
                        .toBodilessEntity()
        ).isInstanceOf(HttpClientErrorException.BadRequest.class)
                .satisfies(e -> {
                    String body = ((HttpClientErrorException.BadRequest) e).getResponseBodyAsString();
                    assertThat(body).contains("fieldErrors");
                    assertThat(body).contains("unit");
                    assertThat(body).contains("Unit is required");
                });

        // quantity zero → 400
        assertThatThrownBy(() ->
                restClient.post()
                        .uri(uriBuilder -> uriBuilder.path("/api/costcontrol/recipes")
                                .queryParam("outletId", outletId).build())
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + accessToken)
                        .body(Map.of(
                                "name", "Validation Recipe",
                                "category", "APPETIZER",
                                "sellingPrice", 25000,
                                "yieldQuantity", 4,
                                "yieldUnit", "portions",
                                "lineItems", List.of(Map.of(
                                        "itemId", itemId,
                                        "quantity", 0,
                                        "unit", "grams"
                                ))
                        ))
                        .retrieve()
                        .toBodilessEntity()
        ).isInstanceOf(HttpClientErrorException.BadRequest.class)
                .satisfies(e -> {
                    String body = ((HttpClientErrorException.BadRequest) e).getResponseBodyAsString();
                    assertThat(body).contains("fieldErrors");
                    assertThat(body).contains("quantity");
                    assertThat(body).contains("Quantity must be positive");
                });

        // quantity negative → 400
        assertThatThrownBy(() ->
                restClient.post()
                        .uri(uriBuilder -> uriBuilder.path("/api/costcontrol/recipes")
                                .queryParam("outletId", outletId).build())
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + accessToken)
                        .body(Map.of(
                                "name", "Validation Recipe",
                                "category", "APPETIZER",
                                "sellingPrice", 25000,
                                "yieldQuantity", 4,
                                "yieldUnit", "portions",
                                "lineItems", List.of(Map.of(
                                        "itemId", itemId,
                                        "quantity", -0.5,
                                        "unit", "grams"
                                ))
                        ))
                        .retrieve()
                        .toBodilessEntity()
        ).isInstanceOf(HttpClientErrorException.BadRequest.class)
                .satisfies(e -> {
                    String body = ((HttpClientErrorException.BadRequest) e).getResponseBodyAsString();
                    assertThat(body).contains("fieldErrors");
                    assertThat(body).contains("quantity");
                    assertThat(body).contains("Quantity must be positive");
                });

        // missing itemId → 400
        assertThatThrownBy(() ->
                restClient.post()
                        .uri(uriBuilder -> uriBuilder.path("/api/costcontrol/recipes")
                                .queryParam("outletId", outletId).build())
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + accessToken)
                        .body(Map.of(
                                "name", "Validation Recipe",
                                "category", "APPETIZER",
                                "sellingPrice", 25000,
                                "yieldQuantity", 4,
                                "yieldUnit", "portions",
                                "lineItems", List.of(Map.of(
                                        "quantity", 0.5,
                                        "unit", "grams"
                                ))
                        ))
                        .retrieve()
                        .toBodilessEntity()
        ).isInstanceOf(HttpClientErrorException.BadRequest.class)
                .satisfies(e -> {
                    String body = ((HttpClientErrorException.BadRequest) e).getResponseBodyAsString();
                    assertThat(body).contains("fieldErrors");
                    assertThat(body).contains("itemId");
                    assertThat(body).contains("Item ID is required");
                });
    }
}
