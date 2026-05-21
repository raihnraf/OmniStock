package com.omnistock.inventory.service;

import com.omnistock.inventory.domain.Item;
import com.omnistock.inventory.domain.OpnameItem;
import com.omnistock.inventory.domain.OpnameSession;
import com.omnistock.inventory.domain.OpnameStatus;
import com.omnistock.inventory.dto.OpnameItemRequest;
import com.omnistock.inventory.dto.OpnameItemResponse;
import com.omnistock.inventory.dto.OpnameSessionRequest;
import com.omnistock.inventory.dto.OpnameSessionResponse;
import com.omnistock.inventory.mapper.OpnameMapper;
import com.omnistock.inventory.repository.ItemRepository;
import com.omnistock.inventory.repository.OpnameItemRepository;
import com.omnistock.inventory.repository.OpnameSessionRepository;
import com.omnistock.shared.domain.Outlet;
import com.omnistock.shared.exception.OutletNotFoundException;
import com.omnistock.shared.repository.OutletRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
public class OpnameService {

    private final OpnameSessionRepository opnameSessionRepository;
    private final OpnameItemRepository opnameItemRepository;
    private final ItemRepository itemRepository;
    private final OutletRepository outletRepository;
    private final StockBalanceService stockBalanceService;
    private final StockMovementService stockMovementService;
    private final com.omnistock.shared.service.IngredientCostQueryService ingredientCostQueryService;
    private final OpnameMapper opnameMapper;

    public OpnameService(OpnameSessionRepository opnameSessionRepository,
                         OpnameItemRepository opnameItemRepository,
                         ItemRepository itemRepository,
                         OutletRepository outletRepository,
                         StockBalanceService stockBalanceService,
                         StockMovementService stockMovementService,
                         com.omnistock.shared.service.IngredientCostQueryService ingredientCostQueryService,
                         OpnameMapper opnameMapper) {
        this.opnameSessionRepository = opnameSessionRepository;
        this.opnameItemRepository = opnameItemRepository;
        this.itemRepository = itemRepository;
        this.outletRepository = outletRepository;
        this.stockBalanceService = stockBalanceService;
        this.stockMovementService = stockMovementService;
        this.ingredientCostQueryService = ingredientCostQueryService;
        this.opnameMapper = opnameMapper;
    }

    @Transactional
    public OpnameSessionResponse createSession(UUID outletId, OpnameSessionRequest request) {
        Outlet outlet = outletRepository.findById(outletId)
                .orElseThrow(() -> new OutletNotFoundException(outletId));

        OpnameSession session = OpnameSession.create(outlet, request.periodStart(), request.periodEnd(), null);
        session = opnameSessionRepository.save(session);

        return toSessionResponse(session, 0);
    }

    @Transactional
    public OpnameItemResponse recordCount(UUID sessionId, OpnameItemRequest request) {
        OpnameSession session = opnameSessionRepository.findById(sessionId)
                .orElseThrow(() -> new IllegalArgumentException("Opname session not found: " + sessionId));

        if (!session.isDraft()) {
            throw new IllegalStateException("Can only record counts in DRAFT status, current: " + session.getStatus());
        }

        Item item = itemRepository.findById(request.itemId())
                .orElseThrow(() -> new IllegalArgumentException("Item not found: " + request.itemId()));

        BigDecimal systemQty = stockBalanceService.getBalance(item.getId(), session.getOutlet().getId());
        BigDecimal unitCost = ingredientCostQueryService.getWeightedAverageCost(item.getId(), session.getOutlet().getId());

        OpnameItem opnameItem;
        var existing = opnameItemRepository.findBySessionAndItem(sessionId, request.itemId());
        if (existing.isPresent()) {
            opnameItem = existing.get();
            opnameItem.updatePhysicalQuantity(request.physicalQuantity());
            opnameItem.setNotes(request.notes());
        } else {
            opnameItem = OpnameItem.create(session, item, systemQty, request.physicalQuantity(),
                    unitCost, null);
            opnameItem.setNotes(request.notes());
        }

        opnameItem = opnameItemRepository.save(opnameItem);
        return opnameMapper.toResponse(opnameItem);
    }

    @Transactional
    public OpnameSessionResponse submitSession(UUID sessionId) {
        OpnameSession session = opnameSessionRepository.findById(sessionId)
                .orElseThrow(() -> new IllegalArgumentException("Opname session not found: " + sessionId));

        session.submit(null);
        session = opnameSessionRepository.save(session);

        int itemCount = opnameItemRepository.findBySession(sessionId).size();
        return toSessionResponse(session, itemCount);
    }

    @Transactional
    public OpnameSessionResponse approveSession(UUID sessionId) {
        OpnameSession session = opnameSessionRepository.findById(sessionId)
                .orElseThrow(() -> new IllegalArgumentException("Opname session not found: " + sessionId));

        if (session.getStatus() != OpnameStatus.SUBMITTED) {
            throw new IllegalStateException("Can only approve SUBMITTED sessions, current: " + session.getStatus());
        }

        session.approve(null);

        List<OpnameItem> items = opnameItemRepository.findBySession(sessionId);
        for (OpnameItem item : items) {
            if (item.getVariance().compareTo(BigDecimal.ZERO) != 0) {
                var movementRequest = new com.omnistock.inventory.dto.StockMovementRequest(
                        com.omnistock.inventory.domain.MovementType.OPNAME,
                        item.getVariance(),
                        null,
                        "Opname adjustment: " + session.getId(),
                        sessionId,
                        "OPNAME"
                );
                stockMovementService.recordMovement(item.getItem().getId(), movementRequest);
            }
        }

        session.markAdjusted();
        session = opnameSessionRepository.save(session);

        int itemCount = items.size();
        return toSessionResponse(session, itemCount);
    }

    @Transactional
    public OpnameSessionResponse cancelSession(UUID sessionId) {
        OpnameSession session = opnameSessionRepository.findById(sessionId)
                .orElseThrow(() -> new IllegalArgumentException("Opname session not found: " + sessionId));

        session.cancel(null);
        session = opnameSessionRepository.save(session);

        int itemCount = opnameItemRepository.findBySession(sessionId).size();
        return toSessionResponse(session, itemCount);
    }

    @Transactional(readOnly = true)
    public List<OpnameSessionResponse> listSessions(UUID outletId, int page, int size) {
        PageRequest pageRequest = PageRequest.of(page, size, Sort.by("createdAt").descending());
        List<OpnameSession> sessions = opnameSessionRepository.findByOutletIdOrderByCreatedAtDesc(outletId, pageRequest);
        return sessions.stream()
                .map(s -> toSessionResponse(s, opnameItemRepository.findBySession(s.getId()).size()))
                .toList();
    }

    @Transactional(readOnly = true)
    public OpnameSessionResponse getSession(UUID sessionId) {
        OpnameSession session = opnameSessionRepository.findById(sessionId)
                .orElseThrow(() -> new IllegalArgumentException("Opname session not found: " + sessionId));
        int itemCount = opnameItemRepository.findBySession(sessionId).size();
        return toSessionResponse(session, itemCount);
    }

    @Transactional(readOnly = true)
    public List<OpnameItemResponse> getSessionItems(UUID sessionId) {
        opnameSessionRepository.findById(sessionId)
                .orElseThrow(() -> new IllegalArgumentException("Opname session not found: " + sessionId));

        return opnameItemRepository.findBySession(sessionId).stream()
                .map(opnameMapper::toResponse)
                .toList();
    }

    private OpnameSessionResponse toSessionResponse(OpnameSession session, int itemCount) {
        return new OpnameSessionResponse(
                session.getId(),
                session.getOutlet().getId(),
                session.getOutlet().getName(),
                session.getPeriodStart(),
                session.getPeriodEnd(),
                session.getStatus(),
                itemCount,
                session.getCreatedAt(),
                session.getSubmittedAt(),
                session.getApprovedAt()
        );
    }
}
