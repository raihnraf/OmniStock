package com.omnistock.inventory.service;

import com.omnistock.inventory.domain.Item;
import com.omnistock.inventory.repository.ItemRepository;
import com.omnistock.inventory.repository.StockMovementRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class StockBalanceService {

    private static final Logger log = LoggerFactory.getLogger(StockBalanceService.class);
    private static final String CACHE_KEY_PREFIX = "stock:balance:";
    private static final Duration CACHE_TTL = Duration.ofHours(1);

    private final StockMovementRepository stockMovementRepository;
    private final ItemRepository itemRepository;
    private final RedisTemplate<String, Object> redisTemplate;

    public StockBalanceService(StockMovementRepository stockMovementRepository,
                               ItemRepository itemRepository,
                               RedisTemplate<String, Object> redisTemplate) {
        this.stockMovementRepository = stockMovementRepository;
        this.itemRepository = itemRepository;
        this.redisTemplate = redisTemplate;
    }

    @Transactional(readOnly = true)
    public BigDecimal getBalance(UUID itemId, UUID outletId) {
        String cacheKey = CACHE_KEY_PREFIX + itemId + ":" + outletId;

        Object cached = redisTemplate.opsForValue().get(cacheKey);
        if (cached != null) {
            return new BigDecimal(cached.toString());
        }

        BigDecimal balance = stockMovementRepository.sumQuantityByItemIdAndOutletId(itemId, outletId);
        redisTemplate.opsForValue().set(cacheKey, balance.toPlainString(), CACHE_TTL);
        return balance;
    }

    public void invalidateBalance(UUID itemId, UUID outletId) {
        String cacheKey = CACHE_KEY_PREFIX + itemId + ":" + outletId;
        Boolean deleted = redisTemplate.delete(cacheKey);
        log.debug("Invalidated balance cache for item={} outlet={}, deleted={}", itemId, outletId, deleted);
    }

    @Transactional(readOnly = true)
    public Map<UUID, BigDecimal> getAllBalancesForOutlet(UUID outletId) {
        List<Item> items = itemRepository.findByOutletIdAndIsActiveTrue(outletId);
        Map<UUID, BigDecimal> balances = new HashMap<>();
        for (Item item : items) {
            balances.put(item.getId(), getBalance(item.getId(), outletId));
        }
        return balances;
    }
}
