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
import org.springframework.web.client.RestClient;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class ConcurrentStockMovementTest {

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
        Outlet outlet = new Outlet(OutletType.RESTAURANT, "Test Outlet", "TEST-" + UUID.randomUUID().toString().substring(0, 8));
        outlet.setAddress("123 Test Street");
        outletRepository.save(outlet);
        outletId = outlet.getId().toString();

        User user = new User("concr-" + UUID.randomUUID() + "@example.com",
                passwordEncoder.encode("password123"), "Concurrent Admin");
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

    private String createItem(String code, String name) {
        @SuppressWarnings("unchecked")
        Map<String, Object> itemBody = restClient().post()
                .uri(uriBuilder -> uriBuilder.path("/api/inventory/items")
                        .queryParam("outletId", outletId).build())
                .contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + accessToken)
                .body(Map.of(
                        "category", "RAW_MATERIAL",
                        "name", name,
                        "code", code,
                        "description", "Concurrent test item",
                        "baseUnit", "kg"
                ))
                .retrieve()
                .body(Map.class);
        return (String) itemBody.get("id");
    }

    @Test
    void concurrentStockIn_allSucceedFinalBalanceCorrect() throws InterruptedException {
        String itemId = createItem("CONC-" + UUID.randomUUID().toString().substring(0, 8), "Concurrent StockIn Item");

        int threadCount = 10;
        int qtyPerThread = 5;
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch latch = new CountDownLatch(threadCount);
        AtomicInteger successCount = new AtomicInteger(0);

        for (int i = 0; i < threadCount; i++) {
            executor.submit(() -> {
                try {
                    restClient().post()
                            .uri("/api/inventory/items/{itemId}/movements", itemId)
                            .contentType(MediaType.APPLICATION_JSON)
                            .header("Authorization", "Bearer " + accessToken)
                            .body(Map.of(
                                    "movementType", "STOCK_IN",
                                    "quantity", 5,
                                    "unitCost", 10
                            ))
                            .retrieve()
                            .toBodilessEntity();
                    successCount.incrementAndGet();
                } catch (Exception e) {
                    // Lock contention or other error
                } finally {
                    latch.countDown();
                }
            });
        }

        latch.await();
        executor.shutdown();

        assertThat(successCount.get()).isEqualTo(threadCount);

        @SuppressWarnings("unchecked")
        Map<String, Object> balanceResponse = restClient().get()
                .uri("/api/inventory/items/{itemId}/balance", itemId)
                .header("Authorization", "Bearer " + accessToken)
                .retrieve()
                .body(Map.class);

        BigDecimal expectedBalance = BigDecimal.valueOf(threadCount * qtyPerThread);
        assertThat(new BigDecimal(balanceResponse.get("balance").toString()))
                .isEqualByComparingTo(expectedBalance);
    }

    @Test
    void concurrentStockOut_withLocking_balanceNeverNegative() throws InterruptedException {
        String itemId = createItem("CONCO-" + UUID.randomUUID().toString().substring(0, 8), "Concurrent StockOut Item");

        // Seed 20 units
        restClient().post()
                .uri("/api/inventory/items/{itemId}/movements", itemId)
                .contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + accessToken)
                .body(Map.of(
                        "movementType", "STOCK_IN",
                        "quantity", 20,
                        "unitCost", 10000
                ))
                .retrieve()
                .toBodilessEntity();

        int threadCount = 5;
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch latch = new CountDownLatch(threadCount);
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failureCount = new AtomicInteger(0);

        for (int i = 0; i < threadCount; i++) {
            executor.submit(() -> {
                try {
                    restClient().post()
                            .uri("/api/inventory/items/{itemId}/movements", itemId)
                            .contentType(MediaType.APPLICATION_JSON)
                            .header("Authorization", "Bearer " + accessToken)
                            .body(Map.of(
                                    "movementType", "STOCK_OUT",
                                    "quantity", 10,
                                    "reason", "Concurrent test"
                            ))
                            .retrieve()
                            .toBodilessEntity();
                    successCount.incrementAndGet();
                } catch (Exception e) {
                    failureCount.incrementAndGet();
                } finally {
                    latch.countDown();
                }
            });
        }

        latch.await();
        executor.shutdown();

        // With 20 starting stock and 5 threads trying to stock-out 10 each,
        // only 2 should succeed (20/10=2), 3 should fail due to pessimistic locking
        assertThat(successCount.get()).isEqualTo(2);
        assertThat(failureCount.get()).isEqualTo(3);

        @SuppressWarnings("unchecked")
        Map<String, Object> balanceResponse = restClient().get()
                .uri("/api/inventory/items/{itemId}/balance", itemId)
                .header("Authorization", "Bearer " + accessToken)
                .retrieve()
                .body(Map.class);

        assertThat(new BigDecimal(balanceResponse.get("balance").toString())).isZero();
    }
}
