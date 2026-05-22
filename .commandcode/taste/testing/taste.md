# testing
- For integration test setup, create outlet and user via repository directly (not via API), then login via REST API. User must have outlet association via `user.setOutlets(Set.of(outlet))` for OutletScopingFilter. Confidence: 0.85
- Do not use @Transactional on @BeforeEach in integration tests — HTTP calls don't participate in the same transaction. Confidence: 0.85
- Stock movement API endpoint is POST /api/inventory/items/{itemId}/movements, not /api/inventory/stock-movements. Confidence: 0.85
- Use consistent Testcontainers config: PostgreSQLContainer("postgres:16") + GenericContainer("redis:7.4-alpine") with @DynamicPropertySource for datasource/redis properties. Confidence: 0.75
- When asserting JSON responses from Java records in REST tests, use the exact record field name as the JSON key (e.g., foodCostPercentage not foodCostPct, unitCost not weightedAvgCost, type not outletType). Confidence: 0.70
- IllegalArgumentException thrown in services is caught by GlobalExceptionHandler and returns 400 Bad Request, not 500 Internal Server Error. Confidence: 0.70
- Mark architecture drift detection tests (like ModuleVerificationTest) as known failing with a clear reference to the audit finding (e.g., A-2.2) rather than disabling them permanently — they serve as important signals. Confidence: 0.70
