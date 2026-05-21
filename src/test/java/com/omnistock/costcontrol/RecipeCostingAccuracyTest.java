package com.omnistock.costcontrol;

import com.omnistock.costcontrol.domain.Recipe;
import com.omnistock.costcontrol.domain.RecipeCategory;
import com.omnistock.costcontrol.domain.RecipeLineItem;
import com.omnistock.costcontrol.repository.RecipeLineItemRepository;
import com.omnistock.costcontrol.repository.RecipeRepository;
import com.omnistock.inventory.domain.Item;
import com.omnistock.inventory.domain.ItemCategory;
import com.omnistock.inventory.domain.MovementType;
import com.omnistock.inventory.domain.StockMovement;
import com.omnistock.inventory.domain.UnitConversion;
import com.omnistock.inventory.repository.ItemRepository;
import com.omnistock.inventory.repository.StockMovementRepository;
import com.omnistock.inventory.repository.UnitConversionRepository;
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
import static org.assertj.core.api.Assertions.within;

@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class RecipeCostingAccuracyTest {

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
    private ItemRepository itemRepository;

    @Autowired
    private UnitConversionRepository unitConversionRepository;

    @Autowired
    private StockMovementRepository stockMovementRepository;

    @Autowired
    private RecipeRepository recipeRepository;

    @Autowired
    private RecipeLineItemRepository recipeLineItemRepository;

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    @LocalServerPort
    private int port;

    private Outlet outlet;
    private String outletId;
    private String accessToken;

    private RestClient restClient() {
        return RestClient.create("http://localhost:" + port);
    }

    @BeforeEach
    void setUp() {
        redisTemplate.getConnectionFactory().getConnection().serverCommands().flushDb();

        outlet = new Outlet(OutletType.RESTAURANT, "RC Test Outlet", "RC-" + UUID.randomUUID().toString().substring(0, 8));
        outlet.setAddress("456 RC Test Street");
        outletRepository.save(outlet);
        outletId = outlet.getId().toString();

        User user = new User("rc-" + UUID.randomUUID() + "@example.com",
                passwordEncoder.encode("password123"), "RC Admin");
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
    void recipeCost_correctForKgItemWithGramUsage() {
        RestClient client = restClient();

        // 1. Create item: Flour, base unit = kg
        Item flour = new Item(outlet, ItemCategory.RAW_MATERIAL,
                "RC Flour", "RCF-" + UUID.randomUUID().toString().substring(0, 8), "kg");
        itemRepository.save(flour);

        // 2. Create unit conversion: g → kg (factor = 0.001)
        UnitConversion gToKg = UnitConversion.create(flour, "g", "kg", new BigDecimal("0.001"));
        unitConversionRepository.save(gToKg);

        // 3. Create STOCK_IN movements for weighted average cost
        //    Batch 1: 10 kg @ 45,000/kg = 450,000
        //    Batch 2: 5 kg @ 55,000/kg = 275,000
        //    Weighted avg: 725,000 / 15 = 48,333.3333 → 48,333.3333
        StockMovement batch1 = StockMovement.stockIn(flour, flour.getOutlet(), new BigDecimal("10"),
                new BigDecimal("45000"), "Batch 1", null, null, null);
        StockMovement batch2 = StockMovement.stockIn(flour, flour.getOutlet(), new BigDecimal("5"),
                new BigDecimal("55000"), "Batch 2", null, null, null);
        stockMovementRepository.saveAll(List.of(batch1, batch2));

        // 4. Create recipe: 500g flour, selling price 100,000
        Recipe recipe = Recipe.create(outlet.getId(), "RC Test Bread", RecipeCategory.MAIN_COURSE,
                new BigDecimal("100000"), BigDecimal.ONE, "portion");
        recipe = recipeRepository.save(recipe);

        RecipeLineItem lineItem = RecipeLineItem.create(flour.getId(), new BigDecimal("500"), "g");
        lineItem.setRecipe(recipe);
        recipeLineItemRepository.save(lineItem);

        // 5. Call costing API
        @SuppressWarnings("unchecked")
        Map<String, Object> costBody = client.get()
                .uri("/api/costcontrol/recipes/{id}/cost?outletId={outletId}", recipe.getId(), outletId)
                .header("Authorization", "Bearer " + accessToken)
                .retrieve()
                .body(Map.class);

        // 6. Assert total cost
        //    500g = 0.5 kg
        //    0.5 × 48,333.3333 = 24,166.6667
        BigDecimal totalCost = new BigDecimal(costBody.get("totalCost").toString());
        assertThat(totalCost).isCloseTo(new BigDecimal("24166.6667"), within(new BigDecimal("0.01")));

        // 7. Assert food cost %
        //    (24,166.6667 / 100,000) × 100 = 24.1667%
        BigDecimal foodCostPct = new BigDecimal(costBody.get("foodCostPercentage").toString());
        assertThat(foodCostPct).isCloseTo(new BigDecimal("24.1667"), within(new BigDecimal("0.01")));

        // 8. Assert margin
        //    100,000 - 24,166.6667 = 75,833.3333
        BigDecimal margin = new BigDecimal(costBody.get("margin").toString());
        assertThat(margin).isCloseTo(new BigDecimal("75833.3333"), within(new BigDecimal("0.01")));

        // 9. Assert line item cost details
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> lineCosts = (List<Map<String, Object>>) costBody.get("lineCosts");
        assertThat(lineCosts).hasSize(1);
        Map<String, Object> lineCost = lineCosts.get(0);
        assertThat(lineCost.get("itemId").toString()).isEqualTo(flour.getId().toString());
        assertThat(new BigDecimal(lineCost.get("lineCost").toString()))
                .isCloseTo(new BigDecimal("24166.6667"), within(new BigDecimal("0.01")));
        assertThat(new BigDecimal(lineCost.get("unitCost").toString()))
                .isCloseTo(new BigDecimal("48333.3333"), within(new BigDecimal("0.01")));
    }

    @Test
    void recipeCost_precisionWithOneGramUsage() {
        RestClient client = restClient();

        // 1. Create item: Sugar, base unit = kg
        Item sugar = new Item(outlet, ItemCategory.RAW_MATERIAL,
                "RC Sugar", "RCS-" + UUID.randomUUID().toString().substring(0, 8), "kg");
        itemRepository.save(sugar);

        // 2. Unit conversion: g → kg (factor = 0.001)
        UnitConversion gToKg = UnitConversion.create(sugar, "g", "kg", new BigDecimal("0.001"));
        unitConversionRepository.save(gToKg);

        // 3. STOCK_IN: 1 kg @ 50,000/kg → weighted avg = 50,000
        StockMovement stockIn = StockMovement.stockIn(sugar, sugar.getOutlet(), BigDecimal.ONE,
                new BigDecimal("50000"), "Single batch", null, null, null);
        stockMovementRepository.save(stockIn);

        // 4. Recipe using 1 g of sugar
        Recipe recipe = Recipe.create(outlet.getId(), "RC 1g Test", RecipeCategory.BEVERAGE,
                new BigDecimal("50000"), BigDecimal.ONE, "cup");
        recipe = recipeRepository.save(recipe);

        RecipeLineItem lineItem = RecipeLineItem.create(sugar.getId(), BigDecimal.ONE, "g");
        lineItem.setRecipe(recipe);
        recipeLineItemRepository.save(lineItem);

        // 5. Call costing API
        @SuppressWarnings("unchecked")
        Map<String, Object> costBody = client.get()
                .uri("/api/costcontrol/recipes/{id}/cost?outletId={outletId}", recipe.getId(), outletId)
                .header("Authorization", "Bearer " + accessToken)
                .retrieve()
                .body(Map.class);

        // 6. 1g = 0.001 kg → 0.001 × 50,000 = 50.0000
        BigDecimal totalCost = new BigDecimal(costBody.get("totalCost").toString());
        assertThat(totalCost).isCloseTo(new BigDecimal("50.0000"), within(new BigDecimal("0.01")));
    }

    @Test
    void recipeCost_handlesMissingUnitConversion() {
        RestClient client = restClient();

        // 1. Create item without unit conversion
        Item spice = new Item(outlet, ItemCategory.RAW_MATERIAL,
                "RC Spice", "RCS-" + UUID.randomUUID().toString().substring(0, 8), "kg");
        itemRepository.save(spice);

        // 2. STOCK_IN for cost
        StockMovement stockIn = StockMovement.stockIn(spice, spice.getOutlet(), new BigDecimal("2"),
                new BigDecimal("25000"), "Batch", null, null, null);
        stockMovementRepository.save(stockIn);

        // 3. Recipe uses "g" but no g→kg conversion exists
        Recipe recipe = Recipe.create(outlet.getId(), "RC No Conversion", RecipeCategory.SAUCE,
                new BigDecimal("100000"), BigDecimal.ONE, "bottle");
        recipe = recipeRepository.save(recipe);

        RecipeLineItem lineItem = RecipeLineItem.create(spice.getId(), new BigDecimal("100"), "g");
        lineItem.setRecipe(recipe);
        recipeLineItemRepository.save(lineItem);

        // 4. Expect 400 error when conversion is missing
        try {
            client.get()
                    .uri("/api/costcontrol/recipes/{id}/cost?outletId={outletId}", recipe.getId(), outletId)
                    .header("Authorization", "Bearer " + accessToken)
                    .retrieve()
                    .body(Map.class);
            assertThat(false).as("Expected 400 for missing unit conversion").isTrue();
        } catch (org.springframework.web.client.HttpClientErrorException.BadRequest e) {
            assertThat(e.getStatusCode().value()).isEqualTo(400);
        }
    }

    @Test
    void recipeCost_usesSameUnitNoConversionNeeded() {
        RestClient client = restClient();

        // 1. Create item: Eggs, base unit = piece
        Item eggs = new Item(outlet, ItemCategory.RAW_MATERIAL,
                "RC Eggs", "RCE-" + UUID.randomUUID().toString().substring(0, 8), "piece");
        itemRepository.save(eggs);

        // 2. STOCK_IN: 30 pieces @ 3000/piece = 90,000 → weighted avg = 3000
        StockMovement stockIn = StockMovement.stockIn(eggs, eggs.getOutlet(), new BigDecimal("30"),
                new BigDecimal("3000"), "Egg batch", null, null, null);
        stockMovementRepository.save(stockIn);

        // 3. Recipe uses same unit as base unit: 2 piece
        Recipe recipe = Recipe.create(outlet.getId(), "RC Omelette", RecipeCategory.MAIN_COURSE,
                new BigDecimal("25000"), BigDecimal.ONE, "portion");
        recipe = recipeRepository.save(recipe);

        RecipeLineItem lineItem = RecipeLineItem.create(eggs.getId(), new BigDecimal("2"), "piece");
        lineItem.setRecipe(recipe);
        recipeLineItemRepository.save(lineItem);

        // 4. Call costing API
        @SuppressWarnings("unchecked")
        Map<String, Object> costBody = client.get()
                .uri("/api/costcontrol/recipes/{id}/cost?outletId={outletId}", recipe.getId(), outletId)
                .header("Authorization", "Bearer " + accessToken)
                .retrieve()
                .body(Map.class);

        // 5. 2 piece × 3000/piece = 6000
        BigDecimal totalCost = new BigDecimal(costBody.get("totalCost").toString());
        assertThat(totalCost).isEqualByComparingTo("6000.0000");
    }

    @Test
    void recipeCost_zeroWhenNoStockInMovements() {
        RestClient client = restClient();

        // 1. Create item with no stock movements
        Item ingredient = new Item(outlet, ItemCategory.RAW_MATERIAL,
                "RC No Stock", "RCN-" + UUID.randomUUID().toString().substring(0, 8), "kg");
        itemRepository.save(ingredient);

        // 2. Unit conversion: g → kg
        UnitConversion gToKg = UnitConversion.create(ingredient, "g", "kg", new BigDecimal("0.001"));
        unitConversionRepository.save(gToKg);

        // 3. Recipe
        Recipe recipe = Recipe.create(outlet.getId(), "RC Zero Cost", RecipeCategory.OTHER,
                new BigDecimal("50000"), BigDecimal.ONE, "portion");
        recipe = recipeRepository.save(recipe);

        RecipeLineItem lineItem = RecipeLineItem.create(ingredient.getId(), new BigDecimal("500"), "g");
        lineItem.setRecipe(recipe);
        recipeLineItemRepository.save(lineItem);

        // 4. Cost API — should return 0
        @SuppressWarnings("unchecked")
        Map<String, Object> costBody = client.get()
                .uri("/api/costcontrol/recipes/{id}/cost?outletId={outletId}", recipe.getId(), outletId)
                .header("Authorization", "Bearer " + accessToken)
                .retrieve()
                .body(Map.class);

        BigDecimal totalCost = new BigDecimal(costBody.get("totalCost").toString());
        assertThat(totalCost).isEqualByComparingTo("0");
    }

    @Test
    void recipeCost_yieldAdjustedCostIsCorrect() {
        RestClient client = restClient();

        // 1. Create item, unit conversion, stock movement (weighted avg = 50,000)
        Item flour = new Item(outlet, ItemCategory.RAW_MATERIAL,
                "RC Yield Flour", "RCY-" + UUID.randomUUID().toString().substring(0, 8), "kg");
        itemRepository.save(flour);

        UnitConversion gToKg = UnitConversion.create(flour, "g", "kg", new BigDecimal("0.001"));
        unitConversionRepository.save(gToKg);

        StockMovement stockIn = StockMovement.stockIn(flour, flour.getOutlet(), new BigDecimal("10"),
                new BigDecimal("50000"), "Batch", null, null, null);
        stockMovementRepository.save(stockIn);

        // 2. Recipe: 500g flour (0.5 kg → 25,000 cost), yield = 4 portions
        //    yieldAdjustedCost = 25,000 / 4 = 6,250 per portion
        Recipe recipe = Recipe.create(outlet.getId(), "RC Bread 4 portions", RecipeCategory.MAIN_COURSE,
                new BigDecimal("100000"), new BigDecimal("4"), "portion");
        recipe = recipeRepository.save(recipe);

        RecipeLineItem lineItem = RecipeLineItem.create(flour.getId(), new BigDecimal("500"), "g");
        lineItem.setRecipe(recipe);
        recipeLineItemRepository.save(lineItem);

        // 3. Call costing API
        @SuppressWarnings("unchecked")
        Map<String, Object> costBody = client.get()
                .uri("/api/costcontrol/recipes/{id}/cost?outletId={outletId}", recipe.getId(), outletId)
                .header("Authorization", "Bearer " + accessToken)
                .retrieve()
                .body(Map.class);

        // totalCost = 0.5 × 50,000 = 25,000
        BigDecimal totalCost = new BigDecimal(costBody.get("totalCost").toString());
        assertThat(totalCost).isEqualByComparingTo("25000.0000");

        // yieldAdjustedCost = 25,000 / 4 = 6,250
        BigDecimal yieldAdjusted = new BigDecimal(costBody.get("yieldAdjustedCost").toString());
        assertThat(yieldAdjusted).isEqualByComparingTo("6250.0000");
    }
}
