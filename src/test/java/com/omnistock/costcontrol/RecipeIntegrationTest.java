package com.omnistock.costcontrol;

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
class RecipeIntegrationTest {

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
    private String itemId;

    private RestClient restClient() {
        return restClientBuilder.baseUrl("http://localhost:" + port).build();
    }

    @BeforeEach
    @Transactional
    void setUp() {
        RestClient client = restClient();

        // Signup user (gets STAFF role by default)
        client.post()
                .uri("/api/auth/signup")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of(
                        "email", "recipe-test@example.com",
                        "password", "password123",
                        "fullName", "Recipe Test Chef"
                ))
                .retrieve()
                .toBodilessEntity();

        // Grant ADMIN role via repository
        User user = userRepository.findByEmail("recipe-test@example.com").orElseThrow();
        user.setRoles(java.util.Set.of(Role.ADMIN));
        userRepository.save(user);

        // Login to get access token
        @SuppressWarnings("unchecked")
        Map<String, Object> loginBody = client.post()
                .uri("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of(
                        "email", "recipe-test@example.com",
                        "password", "password123"
                ))
                .retrieve()
                .body(Map.class);
        accessToken = (String) loginBody.get("accessToken");

        // Create an outlet
        @SuppressWarnings("unchecked")
        Map<String, Object> outletBody = client.post()
                .uri("/api/outlets")
                .contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + accessToken)
                .body(Map.of(
                        "name", "Recipe Test Outlet",
                        "type", "RESTAURANT",
                        "code", "RCPT-001",
                        "address", "100 Recipe Avenue"
                ))
                .retrieve()
                .body(Map.class);
        outletId = (String) outletBody.get("id");

        // Create an item for recipe line items
        @SuppressWarnings("unchecked")
        Map<String, Object> itemBody = client.post()
                .uri(uriBuilder -> uriBuilder.path("/api/inventory/items")
                        .queryParam("outletId", outletId).build())
                .contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + accessToken)
                .body(Map.of(
                        "category", "INGREDIENT",
                        "name", "Chicken Breast",
                        "code", "CHICKEN-001",
                        "description", "Fresh chicken breast",
                        "baseUnit", "g"
                ))
                .retrieve()
                .body(Map.class);
        itemId = (String) itemBody.get("id");
    }

    @Test
    void createAndListRecipe() {
        RestClient client = restClient();

        // Create recipe with line items
        Map<String, Object> lineItem = Map.of(
                "itemId", itemId,
                "quantity", 200.0,
                "unit", "g"
        );
        Map<String, Object> recipeRequest = Map.of(
                "name", "Grilled Chicken Salad",
                "category", "MAIN_COURSE",
                "sellingPrice", 75000.0,
                "yieldQuantity", 1.0,
                "yieldUnit", "portion",
                "lineItems", List.of(lineItem)
        );
        var createResponse = client.post()
                .uri(uriBuilder -> uriBuilder.path("/api/costcontrol/recipes")
                        .queryParam("outletId", outletId).build())
                .contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + accessToken)
                .body(recipeRequest)
                .retrieve()
                .toEntity(Map.class);
        assertThat(createResponse.getStatusCode().is2xxSuccessful()).isTrue();
        Map<String, Object> createdRecipe = createResponse.getBody();
        assertThat(createdRecipe).containsKey("id");
        assertThat(createdRecipe.get("name")).isEqualTo("Grilled Chicken Salad");
        assertThat(createdRecipe.get("category")).isEqualTo("MAIN_COURSE");

        // List recipes
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> recipes = client.get()
                .uri(uriBuilder -> uriBuilder.path("/api/costcontrol/recipes")
                        .queryParam("outletId", outletId).build())
                .header("Authorization", "Bearer " + accessToken)
                .retrieve()
                .body(List.class);
        assertThat(recipes).isNotEmpty();
        assertThat(recipes.stream().anyMatch(r -> "Grilled Chicken Salad".equals(r.get("name")))).isTrue();
    }

    @Test
    void getRecipeDetail() {
        RestClient client = restClient();

        // Create recipe first
        Map<String, Object> lineItem = Map.of(
                "itemId", itemId,
                "quantity", 150.0,
                "unit", "g"
        );
        Map<String, Object> recipeRequest = Map.of(
                "name", "Caesar Salad",
                "category", "APPETIZER",
                "sellingPrice", 45000.0,
                "yieldQuantity", 1.0,
                "yieldUnit", "portion",
                "lineItems", List.of(lineItem)
        );
        @SuppressWarnings("unchecked")
        Map<String, Object> createdRecipe = client.post()
                .uri(uriBuilder -> uriBuilder.path("/api/costcontrol/recipes")
                        .queryParam("outletId", outletId).build())
                .contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + accessToken)
                .body(recipeRequest)
                .retrieve()
                .body(Map.class);
        String recipeId = (String) createdRecipe.get("id");

        // Get recipe detail
        @SuppressWarnings("unchecked")
        Map<String, Object> fetchedRecipe = client.get()
                .uri("/api/costcontrol/recipes/{id}?outletId={outletId}", recipeId, outletId)
                .header("Authorization", "Bearer " + accessToken)
                .retrieve()
                .body(Map.class);
        assertThat(fetchedRecipe.get("name")).isEqualTo("Caesar Salad");
        assertThat(fetchedRecipe.get("category")).isEqualTo("APPETIZER");
        // Verify line items are present
        assertThat(fetchedRecipe).containsKey("lineItems");
    }
}
