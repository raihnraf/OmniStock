package com.omnistock.shared;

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
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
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

import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class RbacTest {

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
    private RedisTemplate<String, Object> redisTemplate;

    @LocalServerPort
    private int port;

    private Outlet outletA;
    private Outlet outletB;
    private String adminToken;
    private String staffToken;
    private String chefToken;

    private RestClient restClient() {
        return RestClient.create("http://localhost:" + port);
    }

    @BeforeEach
    void setUp() {
        redisTemplate.getConnectionFactory().getConnection().serverCommands().flushDb();

        outletA = new Outlet(OutletType.RESTAURANT, "RBAC Outlet A", "RBA-" + UUID.randomUUID().toString().substring(0, 8));
        outletA.setAddress("100 RBAC Outlet A Street");
        outletRepository.save(outletA);

        outletB = new Outlet(OutletType.RESTAURANT, "RBAC Outlet B", "RBB-" + UUID.randomUUID().toString().substring(0, 8));
        outletB.setAddress("200 RBAC Outlet B Street");
        outletRepository.save(outletB);

        // Admin user with access to both outlets
        User admin = new User("rbac-admin-" + UUID.randomUUID() + "@example.com",
                passwordEncoder.encode("password123"), "RBAC Admin");
        admin.setRoles(Set.of(Role.ADMIN));
        admin.setOutlets(Set.of(outletA, outletB));
        userRepository.save(admin);

        // STAFF user with access to Outlet A only
        User staff = new User("rbac-staff-" + UUID.randomUUID() + "@example.com",
                passwordEncoder.encode("password123"), "RBAC Staff");
        staff.setRoles(Set.of(Role.STAFF));
        staff.setOutlets(Set.of(outletA));
        userRepository.save(staff);

        // CHEF user with access to Outlet A only
        User chef = new User("rbac-chef-" + UUID.randomUUID() + "@example.com",
                passwordEncoder.encode("password123"), "RBAC Chef");
        chef.setRoles(Set.of(Role.CHEF));
        chef.setOutlets(Set.of(outletA));
        userRepository.save(chef);

        adminToken = login(admin.getEmail());
        staffToken = login(staff.getEmail());
        chefToken = login(chef.getEmail());
    }

    private String login(String email) {
        @SuppressWarnings("unchecked")
        Map<String, Object> body = restClient().post()
                .uri("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("email", email, "password", "password123"))
                .retrieve()
                .body(Map.class);
        return (String) body.get("accessToken");
    }

    // ─── ADMIN-only endpoints ───

    @Test
    void staff_cannotAccessAdminUserEndpoints() {
        RestClient client = restClient();

        assertThatThrownBy(() ->
                client.get()
                        .uri("/api/users")
                        .header("Authorization", "Bearer " + staffToken)
                        .retrieve()
                        .toBodilessEntity())
                .isInstanceOf(HttpClientErrorException.Forbidden.class);

        assertThatThrownBy(() ->
                client.post()
                        .uri("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + staffToken)
                        .body(Map.of("email", "newuser@test.com", "password", "password123", "fullName", "Test User"))
                        .retrieve()
                        .toBodilessEntity())
                .isInstanceOf(HttpClientErrorException.Forbidden.class);
    }

    @Test
    void chef_cannotAccessAdminUserEndpoints() {
        RestClient client = restClient();

        assertThatThrownBy(() ->
                client.get()
                        .uri("/api/users")
                        .header("Authorization", "Bearer " + chefToken)
                        .retrieve()
                        .toBodilessEntity())
                .isInstanceOf(HttpClientErrorException.Forbidden.class);
    }

    @Test
    void admin_canAccessAdminEndpoints() {
        RestClient client = restClient();

        var response = client.get()
                .uri("/api/users")
                .header("Authorization", "Bearer " + adminToken)
                .retrieve()
                .toBodilessEntity();
        assertThat(response.getStatusCode().is2xxSuccessful()).isTrue();

        var outletResponse = client.post()
                .uri("/api/outlets")
                .contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + adminToken)
                .body(Map.of(
                        "type", "RESTAURANT",
                        "name", "New Outlet",
                        "code", "RBN-" + UUID.randomUUID().toString().substring(0, 8),
                        "address", "300 New Street"
                ))
                .retrieve()
                .toBodilessEntity();
        assertThat(outletResponse.getStatusCode().is2xxSuccessful()).isTrue();
    }

    @Test
    void staff_cannotCreateOutlets() {
        RestClient client = restClient();
        assertThatThrownBy(() ->
                client.post()
                        .uri("/api/outlets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + staffToken)
                        .body(Map.of(
                                "type", "RESTAURANT",
                                "name", "Staff Outlet",
                                "code", "RBS-" + UUID.randomUUID().toString().substring(0, 8),
                                "address", "400 Staff Street"
                        ))
                        .retrieve()
                        .toBodilessEntity())
                .isInstanceOf(HttpClientErrorException.Forbidden.class);
    }

    // ─── Procurement RBAC ───

    @Test
    void chef_cannotIssuePurchaseOrders() {
        RestClient client = restClient();

        // Create a supplier first (CHEF cannot do this either, but use admin for setup)
        @SuppressWarnings("unchecked")
        Map<String, Object> supplierBody = client.post()
                .uri("/api/suppliers")
                .contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + adminToken)
                .body(Map.of("code", "RBS-" + UUID.randomUUID().toString().substring(0, 8), "name", "RBAC Supplier"))
                .retrieve()
                .body(Map.class);
        String supplierId = (String) supplierBody.get("id");

        // Create item in Outlet A via admin
        @SuppressWarnings("unchecked")
        Map<String, Object> itemBody = client.post()
                .uri(uriBuilder -> uriBuilder.path("/api/inventory/items")
                        .queryParam("outletId", outletA.getId()).build())
                .contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + adminToken)
                .body(Map.of(
                        "category", "RAW_MATERIAL",
                        "name", "RBAC Item",
                        "code", "RBI-" + UUID.randomUUID().toString().substring(0, 8),
                        "description", "RBAC test item",
                        "baseUnit", "kg"
                ))
                .retrieve()
                .body(Map.class);
        String itemId = (String) itemBody.get("id");

        // Map item to supplier via admin
        client.post()
                .uri("/api/suppliers/{supplierId}/items", supplierId)
                .contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + adminToken)
                .body(Map.of("itemId", itemId, "supplierId", supplierId, "price", 10000, "purchaseUnit", "kg"))
                .retrieve()
                .toBodilessEntity();

        // CHEF tries to create PO → 403
        assertThatThrownBy(() ->
                client.post()
                        .uri("/api/purchase-orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + chefToken)
                        .body(Map.of(
                                "outletId", outletA.getId().toString(),
                                "supplierId", supplierId,
                                "notes", "RBAC Chef PO attempt",
                                "lineItems", java.util.List.of(Map.of(
                                        "itemId", itemId,
                                        "orderedQuantity", 10,
                                        "agreedUnitPrice", 10000,
                                        "purchaseUnit", "kg"
                                ))
                        ))
                        .retrieve()
                        .toBodilessEntity())
                .isInstanceOf(HttpClientErrorException.Forbidden.class);

        // STAFF tries to create PO → 403
        assertThatThrownBy(() ->
                client.post()
                        .uri("/api/purchase-orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + staffToken)
                        .body(Map.of(
                                "outletId", outletA.getId().toString(),
                                "supplierId", supplierId,
                                "notes", "RBAC Staff PO attempt",
                                "lineItems", java.util.List.of(Map.of(
                                        "itemId", itemId,
                                        "orderedQuantity", 10,
                                        "agreedUnitPrice", 10000,
                                        "purchaseUnit", "kg"
                                ))
                        ))
                        .retrieve()
                        .toBodilessEntity())
                .isInstanceOf(HttpClientErrorException.Forbidden.class);
    }

    @Test
    void staff_cannotDeactivateItems() {
        // Create item via admin
        @SuppressWarnings("unchecked")
        Map<String, Object> itemBody = restClient().post()
                .uri(uriBuilder -> uriBuilder.path("/api/inventory/items")
                        .queryParam("outletId", outletA.getId()).build())
                .contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + adminToken)
                .body(Map.of(
                        "category", "RAW_MATERIAL",
                        "name", "RBAC Deactivate Item",
                        "code", "RBD-" + UUID.randomUUID().toString().substring(0, 8),
                        "description", "Deactivate test",
                        "baseUnit", "kg"
                ))
                .retrieve()
                .body(Map.class);
        String itemId = (String) itemBody.get("id");

        // STAFF tries to delete item → 403
        assertThatThrownBy(() ->
                restClient().delete()
                        .uri("/api/inventory/items/" + itemId)
                        .header("Authorization", "Bearer " + staffToken)
                        .retrieve()
                        .toBodilessEntity())
                .isInstanceOf(HttpClientErrorException.Forbidden.class);
    }

    // ─── Cross-outlet isolation (via OutletScopingFilter + Hibernate @Filter) ───
    // NOTE: Hibernate @Filter on Spring Data derived queries (findByIsActiveTrue...)
    // depends on OutletScopingFilter correctly activating the filter. Filter behavior
    // with empty UUID[] on "outlet_id IN ()" is Hibernate-version dependent.
    // This is tracked as security gap A-2.1 in AUDIT.md.

    @Test
    void crossOutletIsolation_itemsListEndpointsExist() {
        RestClient client = restClient();

        // Verify the item list endpoint works for authenticated users (now paginated)
        @SuppressWarnings("unchecked")
        Map<String, Object> page = client.get()
                .uri("/api/inventory/items")
                .header("Authorization", "Bearer " + staffToken)
                .retrieve()
                .body(Map.class);

        assertThat(page).isNotNull();
        assertThat(page.get("content")).isNotNull();
    }

    @Test
    void admin_canAccessOutletEndpoints() {
        RestClient client = restClient();

        // POST /api/outlets requires ADMIN
        @SuppressWarnings("unchecked")
        Map<String, Object> outletResp = client.post()
                .uri("/api/outlets")
                .contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + adminToken)
                .body(Map.of(
                        "type", "RESTAURANT",
                        "name", "RBAC Admin Outlet",
                        "code", "RBA-" + UUID.randomUUID().toString().substring(0, 8),
                        "address", "500 Admin Street"
                ))
                .retrieve()
                .body(Map.class);
        assertThat(outletResp.get("id")).isNotNull();

        // GET /api/outlets
        @SuppressWarnings("unchecked")
        java.util.List<Map<String, Object>> outlets = client.get()
                .uri("/api/outlets")
                .header("Authorization", "Bearer " + adminToken)
                .retrieve()
                .body(java.util.List.class);
        assertThat(outlets).isNotEmpty();
    }

    @Test
    void unauthenticated_usersGetForbidden() {
        RestClient client = restClient();

        assertThatThrownBy(() ->
                client.get()
                        .uri("/api/inventory/items")
                        .retrieve()
                        .toBodilessEntity())
                .isInstanceOf(HttpClientErrorException.Forbidden.class);

        assertThatThrownBy(() ->
                client.get()
                        .uri("/api/purchase-orders")
                        .retrieve()
                        .toBodilessEntity())
                .isInstanceOf(HttpClientErrorException.Forbidden.class);
    }
}
