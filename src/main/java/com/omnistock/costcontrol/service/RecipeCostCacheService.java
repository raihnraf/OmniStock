package com.omnistock.costcontrol.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.omnistock.costcontrol.domain.Recipe;
import com.omnistock.costcontrol.domain.RecipeLineItem;
import com.omnistock.costcontrol.dto.RecipeCostResponse;
import com.omnistock.costcontrol.repository.RecipeLineItemRepository;
import com.omnistock.costcontrol.repository.RecipeRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

@Service
public class RecipeCostCacheService {

    private static final Logger log = LoggerFactory.getLogger(RecipeCostCacheService.class);
    private static final String CACHE_KEY_PREFIX = "recipe:cost:";
    private static final Duration CACHE_TTL = Duration.ofMinutes(30);

    private final RedisTemplate<String, Object> redisTemplate;
    private final RecipeCostingService recipeCostingService;
    private final RecipeLineItemRepository recipeLineItemRepository;
    private final RecipeRepository recipeRepository;
    private final ObjectMapper objectMapper;

    public RecipeCostCacheService(RedisTemplate<String, Object> redisTemplate,
                                  RecipeCostingService recipeCostingService,
                                  RecipeLineItemRepository recipeLineItemRepository,
                                  RecipeRepository recipeRepository,
                                  ObjectMapper objectMapper) {
        this.redisTemplate = redisTemplate;
        this.recipeCostingService = recipeCostingService;
        this.recipeLineItemRepository = recipeLineItemRepository;
        this.recipeRepository = recipeRepository;
        this.objectMapper = objectMapper;
    }

    public RecipeCostResponse getOrComputeCost(UUID recipeId, UUID outletId) {
        String cacheKey = CACHE_KEY_PREFIX + recipeId + ":" + outletId;

        Object cached = redisTemplate.opsForValue().get(cacheKey);
        if (cached != null) {
            try {
                return objectMapper.readValue(cached.toString(), RecipeCostResponse.class);
            } catch (JsonProcessingException e) {
                log.warn("Failed to deserialize cached cost for recipe={}", recipeId, e);
            }
        }

        RecipeCostResponse cost = recipeCostingService.calculateCost(recipeId, outletId);
        try {
            redisTemplate.opsForValue().set(cacheKey, objectMapper.writeValueAsString(cost), CACHE_TTL);
        } catch (JsonProcessingException e) {
            log.warn("Failed to serialize cost for recipe={}", recipeId, e);
        }
        return cost;
    }

    public void invalidateCost(UUID recipeId, UUID outletId) {
        String cacheKey = CACHE_KEY_PREFIX + recipeId + ":" + outletId;
        Boolean deleted = redisTemplate.delete(cacheKey);
        log.debug("Invalidated cost cache for recipe={} outlet={}, deleted={}", recipeId, outletId, deleted);
    }

    public void invalidateAllCostsForIngredient(UUID itemId) {
        List<RecipeLineItem> lines = recipeLineItemRepository.findByItemId(itemId);
        for (RecipeLineItem line : lines) {
            Recipe recipe = recipeRepository.findById(line.getRecipe().getId()).orElse(null);
            if (recipe != null) {
                invalidateCost(line.getRecipe().getId(), recipe.getOutletId());
            }
        }
    }
}
