package com.omnistock.inventory.service;

import com.omnistock.inventory.domain.Item;
import com.omnistock.inventory.domain.MovementType;
import com.omnistock.inventory.domain.StockMovement;
import com.omnistock.inventory.dto.StockBalanceResponse;
import com.omnistock.inventory.dto.StockMovementRequest;
import com.omnistock.inventory.dto.StockMovementResponse;
import com.omnistock.inventory.event.StockChangedEvent;
import com.omnistock.inventory.mapper.StockMovementMapper;
import com.omnistock.inventory.repository.ItemRepository;
import com.omnistock.inventory.repository.StockMovementRepository;
import com.omnistock.shared.domain.AuditActionType;
import com.omnistock.shared.domain.AuditRecord;
import com.omnistock.shared.repository.AuditRecordRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class StockMovementService {

    private final StockMovementRepository stockMovementRepository;
    private final ItemRepository itemRepository;
    private final StockBalanceService stockBalanceService;
    private final AuditRecordRepository auditRecordRepository;
    private final StockMovementMapper stockMovementMapper;
    private final ApplicationEventPublisher eventPublisher;

    public StockMovementService(StockMovementRepository stockMovementRepository,
                                ItemRepository itemRepository,
                                StockBalanceService stockBalanceService,
                                AuditRecordRepository auditRecordRepository,
                                StockMovementMapper stockMovementMapper,
                                ApplicationEventPublisher eventPublisher) {
        this.stockMovementRepository = stockMovementRepository;
        this.itemRepository = itemRepository;
        this.stockBalanceService = stockBalanceService;
        this.auditRecordRepository = auditRecordRepository;
        this.stockMovementMapper = stockMovementMapper;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public StockMovementResponse recordMovement(UUID itemId, StockMovementRequest request) {
        // Lock the Item row to prevent concurrent stock movements for the same item
        Item item = itemRepository.findByIdWithLock(itemId)
                .orElseThrow(() -> new IllegalArgumentException("Item not found: " + itemId));

        if (request.quantity().compareTo(BigDecimal.ZERO) == 0) {
            throw new IllegalArgumentException("Quantity cannot be zero");
        }

        if (request.movementType() == MovementType.STOCK_IN && request.unitCost() == null) {
            throw new IllegalArgumentException("Unit cost is required for STOCK_IN movements");
        }

        // Compute the signed quantity as it will be stored by the factory method,
        // then check if the resulting balance would go negative.
        BigDecimal signedQuantity = computeSignedQuantity(request.movementType(), request.quantity());

        if (signedQuantity.compareTo(BigDecimal.ZERO) < 0) {
            BigDecimal currentBalance = stockBalanceService.getBalance(itemId, item.getOutlet().getId());
            BigDecimal projectedBalance = currentBalance.add(signedQuantity);
            if (projectedBalance.compareTo(BigDecimal.ZERO) < 0) {
                throw new IllegalArgumentException(
                        "Insufficient stock for " + item.getName() + ". Current balance: " + currentBalance +
                        ", attempting to decrease by: " + signedQuantity.abs() + ", would result in: " + projectedBalance);
            }
        }

        StockMovement movement = createMovement(item, request);
        movement = stockMovementRepository.save(movement);

        stockBalanceService.invalidateBalance(itemId, item.getOutlet().getId());
        BigDecimal newBalance = stockBalanceService.getBalance(itemId, item.getOutlet().getId());

        createAudit(mapToAuditAction(request.movementType()), "StockMovement", movement.getId(), item.getOutlet());

        eventPublisher.publishEvent(new StockChangedEvent(
                itemId,
                item.getOutlet().getId(),
                request.movementType(),
                request.quantity(),
                newBalance,
                Instant.now()
        ));

        return stockMovementMapper.toResponse(movement);
    }

    @Transactional(readOnly = true)
    public StockBalanceResponse getBalance(UUID itemId) {
        Item item = itemRepository.findById(itemId)
                .orElseThrow(() -> new IllegalArgumentException("Item not found: " + itemId));

        BigDecimal balance = stockBalanceService.getBalance(itemId, item.getOutlet().getId());
        return new StockBalanceResponse(
                item.getId(),
                item.getName(),
                item.getCode(),
                item.getBaseUnit(),
                balance,
                item.getOutlet().getId(),
                item.getOutlet().getName(),
                Instant.now()
        );
    }

    @Transactional(readOnly = true)
    public List<StockMovementResponse> getMovementHistory(UUID itemId, int page, int size) {
        Item item = itemRepository.findById(itemId)
                .orElseThrow(() -> new IllegalArgumentException("Item not found: " + itemId));

        PageRequest pageRequest = PageRequest.of(page, size, Sort.by("createdAt").descending());
        List<StockMovement> movements = stockMovementRepository.findByItemIdAndOutletIdOrderByCreatedAtDesc(
                itemId, item.getOutlet().getId(), pageRequest);
        return movements.stream()
                .map(stockMovementMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<StockBalanceResponse> getAllBalances(UUID outletId) {
        Map<UUID, BigDecimal> balances = stockBalanceService.getAllBalancesForOutlet(outletId);
        return balances.entrySet().stream()
                .map(entry -> {
                    Item item = itemRepository.findById(entry.getKey()).orElse(null);
                    if (item == null) return null;
                    return new StockBalanceResponse(
                            item.getId(),
                            item.getName(),
                            item.getCode(),
                            item.getBaseUnit(),
                            entry.getValue(),
                            outletId,
                            item.getOutlet().getName(),
                            Instant.now()
                    );
                })
                .filter(r -> r != null)
                .toList();
    }

    private StockMovement createMovement(Item item, StockMovementRequest request) {
        return switch (request.movementType()) {
            case STOCK_IN -> StockMovement.stockIn(
                    item, item.getOutlet(), request.quantity(), request.unitCost(),
                    request.reason(), request.referenceId(), request.referenceType(), null);
            case STOCK_OUT -> StockMovement.stockOut(
                    item, item.getOutlet(), request.quantity(), request.reason(),
                    request.referenceId(), request.referenceType(), null);
            case ADJUSTMENT -> StockMovement.adjustment(
                    item, item.getOutlet(), request.quantity(), request.reason(),
                    request.referenceId(), request.referenceType(), null);
            case WASTE -> StockMovement.waste(
                    item, item.getOutlet(), request.quantity(), request.reason(), null);
            case OPNAME -> StockMovement.opname(
                    item, item.getOutlet(), request.quantity(), request.referenceId(), null);
            case TRANSFER -> {
                // TransferService sends signed quantities: negative for transfer-out, positive for transfer-in
                if (request.quantity().compareTo(BigDecimal.ZERO) < 0) {
                    yield StockMovement.transferOut(
                            item, item.getOutlet(), request.quantity().abs(), request.referenceId(), null);
                } else {
                    yield StockMovement.transferIn(
                            item, item.getOutlet(), request.quantity(), request.unitCost(), request.referenceId(), null);
                }
            }
        };
    }

    private BigDecimal computeSignedQuantity(MovementType type, BigDecimal requestQuantity) {
        return switch (type) {
            case STOCK_IN -> requestQuantity.abs();
            case STOCK_OUT, WASTE -> requestQuantity.abs().negate();
            case TRANSFER -> requestQuantity; // TransferService already sends signed: negative=out, positive=in
            case ADJUSTMENT, OPNAME -> requestQuantity; // Can be positive or negative
        };
    }

    private AuditActionType mapToAuditAction(MovementType type) {
        return switch (type) {
            case STOCK_IN -> AuditActionType.STOCK_IN;
            case STOCK_OUT -> AuditActionType.STOCK_OUT;
            case TRANSFER -> AuditActionType.TRANSFER;
            case ADJUSTMENT -> AuditActionType.ADJUSTMENT;
            case OPNAME -> AuditActionType.OPNAME;
            case WASTE -> AuditActionType.WASTE;
        };
    }

    private void createAudit(AuditActionType actionType, String entityType, UUID entityId, com.omnistock.shared.domain.Outlet outlet) {
        AuditRecord audit = AuditRecord.create(null, outlet, actionType, entityType, entityId, null, null, null);
        auditRecordRepository.save(audit);
    }
}
