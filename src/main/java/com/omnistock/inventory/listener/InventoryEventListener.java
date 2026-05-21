package com.omnistock.inventory.listener;

import com.omnistock.inventory.domain.MovementType;
import com.omnistock.inventory.dto.StockMovementRequest;
import com.omnistock.inventory.service.StockMovementService;
import com.omnistock.shared.event.GoodsReceivedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.UUID;

/**
 * Listens for cross-module events and creates inventory movements.
 * Handles goods receipt from procurement module by creating STOCK_IN movements.
 */
@Component
public class InventoryEventListener {

    private static final Logger log = LoggerFactory.getLogger(InventoryEventListener.class);

    private final StockMovementService stockMovementService;

    public InventoryEventListener(StockMovementService stockMovementService) {
        this.stockMovementService = stockMovementService;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    void onGoodsReceived(GoodsReceivedEvent event) {
        log.info("Goods received for item={}, quantity={}, outlet={}, creating STOCK_IN movement",
                event.itemId(), event.quantity(), event.outletId());

        StockMovementRequest movementRequest = new StockMovementRequest(
                MovementType.STOCK_IN,
                event.quantity(),
                event.unitCost(),
                "Goods receipt: " + event.receiptNumber() + " (PO: " + event.poNumber() + ")",
                null,
                "GOODS_RECEIPT"
        );

        stockMovementService.recordMovement(event.itemId(), movementRequest);
    }
}
