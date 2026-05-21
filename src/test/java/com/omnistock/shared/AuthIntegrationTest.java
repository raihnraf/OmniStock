package com.omnistock.shared;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.client.RestClient;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class AuthIntegrationTest {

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

    @LocalServerPort
    private int port;

    private RestClient restClient() {
        return restClientBuilder.baseUrl("http://localhost:" + port).build();
    }

    @Test
    void signupAndLoginFlow() {
        RestClient client = restClient();

        // 1. Signup
        Map<String, String> signupRequest = Map.of(
                "email", "integration-test@example.com",
                "password", "password123",
                "fullName", "Integration Test User"
        );
        var signupResponse = client.post()
                .uri("/api/auth/signup")
                .contentType(MediaType.APPLICATION_JSON)
                .body(signupRequest)
                .retrieve()
                .toBodilessEntity();
        assertThat(signupResponse.getStatusCode().is2xxSuccessful()).isTrue();

        // 2. Login
        Map<String, String> loginRequest = Map.of(
                "email", "integration-test@example.com",
                "password", "password123"
        );
        @SuppressWarnings("unchecked")
        Map<String, Object> loginBody = client.post()
                .uri("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .body(loginRequest)
                .retrieve()
                .body(Map.class);
        assertThat(loginBody).containsKey("accessToken");
        assertThat(loginBody).containsKey("refreshToken");
        String accessToken = (String) loginBody.get("accessToken");
        String refreshToken = (String) loginBody.get("refreshToken");
        assertThat(accessToken).isNotBlank();
        assertThat(refreshToken).isNotBlank();

        // 3. Refresh token
        Map<String, String> refreshRequest = Map.of("refreshToken", refreshToken);
        @SuppressWarnings("unchecked")
        Map<String, Object> refreshBody = client.post()
                .uri("/api/auth/refresh")
                .contentType(MediaType.APPLICATION_JSON)
                .body(refreshRequest)
                .retrieve()
                .body(Map.class);
        assertThat(refreshBody).containsKey("accessToken");
        assertThat(refreshBody).containsKey("refreshToken");
        // Verify new refresh token is different (rotation)
        assertThat(refreshBody.get("refreshToken")).isNotEqualTo(refreshToken);

        // 4. Logout
        var logoutResponse = client.post()
                .uri("/api/auth/logout")
                .header("Authorization", "Bearer " + refreshToken)
                .retrieve()
                .toBodilessEntity();
        assertThat(logoutResponse.getStatusCode().is2xxSuccessful()).isTrue();

        // 5. Verify old refresh token is blacklisted (should fail)
        try {
            client.post()
                    .uri("/api/auth/refresh")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(refreshRequest)
                    .retrieve()
                    .toBodilessEntity();
            assertThat(false).as("Expected 401 after logout").isTrue();
        } catch (org.springframework.web.client.HttpClientErrorException.Unauthorized e) {
            // Expected — token was blacklisted
        }
    }

    @Test
    void loginWithInvalidCredentialsFails() {
        RestClient client = restClient();
        Map<String, String> loginRequest = Map.of(
                "email", "nonexistent@example.com",
                "password", "wrongpassword"
        );
        try {
            client.post()
                    .uri("/api/auth/login")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(loginRequest)
                    .retrieve()
                    .toBodilessEntity();
            assertThat(false).as("Expected 401 for invalid credentials").isTrue();
        } catch (org.springframework.web.client.HttpClientErrorException.Unauthorized e) {
            // Expected
        }
    }
}
