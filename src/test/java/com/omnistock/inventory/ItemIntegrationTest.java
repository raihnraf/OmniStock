package com.omnistock.inventory;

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
class ItemIntegrationTest {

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
    private String outletId;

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
                        "email", "item-test@example.com",
                        "password", "password123",
                        "fullName", "Item Test Admin"
                ))
                .retrieve()
                .toBodilessEntity();

        // Grant ADMIN role via repository
        User user = userRepository.findByEmail("item-test@example.com").orElseThrow();
        user.setRoles(java.util.Set.of(Role.ADMIN));
        userRepository.save(user);

        // Login to get access token
        @SuppressWarnings("unchecked")
        Map<String, Object> loginBody = restClient().post()
                .uri("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of(
                        "email", "item-test@example.com",
                        "password", "password123"
                ))
                .retrieve()
                .body(Map.class);
        accessToken = (String) loginBody.get("accessToken");

        // Create an outlet for item testing
        @SuppressWarnings("unchecked")
        Map<String, Object> outletBody = restClient().post()
                .uri("/api/outlets")
                .contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + accessToken)
                .body(Map.of(
                        "name", "Test Outlet",
                        "type", "RESTAURANT",
                        "code", "TEST-001",
                        "address", "123 Test Street"
                ))
                .retrieve()
                .body(Map.class);
        outletId = (String) outletBody.get("id");
    }

    @Test
    void createAndListItem() {
        RestClient client = restClient();

        // Create item
        Map<String, Object> itemRequest = Map.of(
                "category", "RAW_MATERIAL",
                "name", "All-Purpose Flour",
                "code", "FLOUR-001",
                "description", "Standard baking flour",
                "baseUnit", "kg"
        );
        var createResponse = client.post()
                .uri(uriBuilder -> uriBuilder.path("/api/inventory/items")
                        .queryParam("outletId", outletId).build())
                .contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + accessToken)
                .body(itemRequest)
                .retrieve()
                .toEntity(Map.class);
        assertThat(createResponse.getStatusCode().is2xxSuccessful()).isTrue();
        Map<String, Object> createdItem = createResponse.getBody();
        assertThat(createdItem).containsKey("id");
        assertThat(createdItem.get("name")).isEqualTo("All-Purpose Flour");
        assertThat(createdItem.get("category")).isEqualTo("RAW_MATERIAL");
        assertThat(createdItem.get("baseUnit")).isEqualTo("kg");

        // List items
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> items = client.get()
                .uri("/api/inventory/items")
                .header("Authorization", "Bearer " + accessToken)
                .retrieve()
                .body(List.class);
        assertThat(items).isNotEmpty();
        assertThat(items.stream().anyMatch(i -> "All-Purpose Flour".equals(i.get("name")))).isTrue();
    }

    @Test
    void getAndUpdateItem() {
        RestClient client = restClient();

        // Create item first
        Map<String, Object> itemRequest = Map.of(
                "category", "INGREDIENT",
                "name", "Butter",
                "code", "BUTTER-001",
                "description", "Unsalted butter",
                "baseUnit", "g"
        );
        @SuppressWarnings("unchecked")
        Map<String, Object> createdItem = client.post()
                .uri(uriBuilder -> uriBuilder.path("/api/inventory/items")
                        .queryParam("outletId", outletId).build())
                .contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + accessToken)
                .body(itemRequest)
                .retrieve()
                .body(Map.class);
        String itemId = (String) createdItem.get("id");

        // Get item detail
        @SuppressWarnings("unchecked")
        Map<String, Object> fetchedItem = client.get()
                .uri("/api/inventory/items/{id}", itemId)
                .header("Authorization", "Bearer " + accessToken)
                .retrieve()
                .body(Map.class);
        assertThat(fetchedItem.get("name")).isEqualTo("Butter");
        assertThat(fetchedItem.get("code")).isEqualTo("BUTTER-001");

        // Update item
        Map<String, Object> updateRequest = Map.of(
                "category", "INGREDIENT",
                "name", "Premium Unsalted Butter",
                "code", "BUTTER-001",
                "description", "High-quality unsalted butter for baking",
                "baseUnit", "g"
        );
        @SuppressWarnings("unchecked")
        Map<String, Object> updatedItem = client.put()
                .uri("/api/inventory/items/{id}", itemId)
                .contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + accessToken)
                .body(updateRequest)
                .retrieve()
                .body(Map.class);
        assertThat(updatedItem.get("name")).isEqualTo("Premium Unsalted Butter");
    }
}
