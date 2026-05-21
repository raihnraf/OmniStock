package com.omnistock.costcontrol.listener;

import com.omnistock.costcontrol.service.RecipeCostCacheService;
import com.omnistock.shared.event.GoodsReceivedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class RecipeCostInvalidationListener {

    private static final Logger log = LoggerFactory.getLogger(RecipeCostInvalidationListener.class);

    private final RecipeCostCacheService cacheService;

    public RecipeCostInvalidationListener(RecipeCostCacheService cacheService) {
        this.cacheService = cacheService;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    void onGoodsReceived(GoodsReceivedEvent event) {
        log.info("Goods received for item={}, invalidating recipe cost caches", event.itemId());
        cacheService.invalidateAllCostsForIngredient(event.itemId());
    }
}
