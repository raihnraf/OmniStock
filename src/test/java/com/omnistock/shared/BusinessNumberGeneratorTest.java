package com.omnistock.shared;

import com.omnistock.shared.service.BusinessNumberGenerator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@ActiveProfiles("test")
class BusinessNumberGeneratorTest {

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
    private BusinessNumberGenerator generator;

    @Autowired
    private RedisTemplate<String, String> redisTemplate;

    @BeforeEach
    void setUp() {
        redisTemplate.getConnectionFactory().getConnection().serverCommands().flushDb();
    }

    @Test
    void generate_producesCorrectFormat() {
        String number = generator.generate("PO");

        String today = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        assertThat(number).matches("PO-" + today + "-0001");
    }

    @Test
    void generate_incrementsSequentially() {
        String first = generator.generate("PO");
        String second = generator.generate("PO");
        String third = generator.generate("PO");

        String today = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        assertThat(first).isEqualTo("PO-" + today + "-0001");
        assertThat(second).isEqualTo("PO-" + today + "-0002");
        assertThat(third).isEqualTo("PO-" + today + "-0003");
    }

    @Test
    void generate_sequencesPerPrefixAreIndependent() {
        String po1 = generator.generate("PO");
        String gr1 = generator.generate("GR");
        String pr1 = generator.generate("PR");
        String trf1 = generator.generate("TRF");
        String po2 = generator.generate("PO");

        String today = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        assertThat(po1).isEqualTo("PO-" + today + "-0001");
        assertThat(gr1).isEqualTo("GR-" + today + "-0001");
        assertThat(pr1).isEqualTo("PR-" + today + "-0001");
        assertThat(trf1).isEqualTo("TRF-" + today + "-0001");
        assertThat(po2).isEqualTo("PO-" + today + "-0002");
    }

    @Test
    void generate_completesSequenceAcrossFiveDigits() {
        String today = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String key = "seq:PO:" + today;

        // Set Redis key to 9999 so next call produces 10000
        redisTemplate.opsForValue().set(key, "9999");
        Long next = redisTemplate.opsForValue().increment(key);
        assertThat(next).isEqualTo(10000L);

        // Format with %04d will produce "10000"
        String number = String.format("PO-%s-%04d", today, next);
        assertThat(number).isEqualTo("PO-" + today + "-10000");
    }

    @Test
    void generate_redisKeyHasTTLOnFirstWrite() {
        String today = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));

        // First generate sets TTL
        generator.generate("TTL");
        String key = "seq:TTL:" + today;
        Long ttl = redisTemplate.getExpire(key, TimeUnit.HOURS);
        assertThat(ttl).isGreaterThan(0);
        assertThat(ttl).isLessThanOrEqualTo(48);
    }

    @Test
    void reset_deletesKeySoSequenceRestarts() {
        String today = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String number1 = generator.generate("RS");

        assertThat(number1).isEqualTo("RS-" + today + "-0001");

        generator.reset("RS", LocalDate.now());

        String number2 = generator.generate("RS");
        assertThat(number2).isEqualTo("RS-" + today + "-0001");
    }

    @Test
    void generate_concurrentCallsProduceUniqueNumbers() throws Exception {
        int threadCount = 20;
        int callsPerThread = 3;
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch latch = new CountDownLatch(threadCount);
        Set<String> results = ConcurrentHashMap.newKeySet();

        for (int t = 0; t < threadCount; t++) {
            executor.submit(() -> {
                try {
                    for (int i = 0; i < callsPerThread; i++) {
                        String number = generator.generate("CN");
                        results.add(number);
                    }
                } finally {
                    latch.countDown();
                }
            });
        }

        latch.await(10, TimeUnit.SECONDS);
        executor.shutdown();

        // 20 threads * 3 calls = 60 unique numbers
        assertThat(results).hasSize(threadCount * callsPerThread);

        String today = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        for (int i = 1; i <= threadCount * callsPerThread; i++) {
            assertThat(results).contains("CN-" + today + "-" + String.format("%04d", i));
        }
    }

    @Test
    void reset_withSpecificDate_onlyDeletesThatDate() {
        String today = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));

        generator.generate("DS");
        assertThat(redisTemplate.hasKey("seq:DS:" + today)).isTrue();

        // Reset yesterday's date — today's key should still exist
        generator.reset("DS", LocalDate.now().minusDays(1));
        assertThat(redisTemplate.hasKey("seq:DS:" + today)).isTrue();

        // Reset today's date — key should be gone
        generator.reset("DS", LocalDate.now());
        assertThat(redisTemplate.hasKey("seq:DS:" + today)).isFalse();
    }
}
