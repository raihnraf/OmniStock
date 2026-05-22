package com.omnistock.inventory.service;

import com.omnistock.inventory.domain.Item;
import com.omnistock.inventory.dto.ItemRequest;
import com.omnistock.inventory.dto.ItemResponse;
import com.omnistock.inventory.mapper.ItemMapper;
import com.omnistock.inventory.repository.ItemRepository;
import com.omnistock.shared.domain.AuditActionType;
import com.omnistock.shared.domain.AuditRecord;
import com.omnistock.shared.domain.Outlet;
import com.omnistock.shared.exception.OutletNotFoundException;
import com.omnistock.shared.repository.AuditRecordRepository;
import com.omnistock.shared.repository.OutletRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class ItemService {

    private final ItemRepository itemRepository;
    private final OutletRepository outletRepository;
    private final AuditRecordRepository auditRecordRepository;
    private final ItemMapper itemMapper;

    public ItemService(ItemRepository itemRepository,
                       OutletRepository outletRepository,
                       AuditRecordRepository auditRecordRepository,
                       ItemMapper itemMapper) {
        this.itemRepository = itemRepository;
        this.outletRepository = outletRepository;
        this.auditRecordRepository = auditRecordRepository;
        this.itemMapper = itemMapper;
    }

    @Transactional
    public ItemResponse createItem(UUID outletId, ItemRequest request) {
        Outlet outlet = outletRepository.findById(outletId)
                .orElseThrow(() -> new OutletNotFoundException(outletId));

        Item item = Item.create(outlet, request.category(), request.name(), request.code(), request.baseUnit());
        item.setDescription(request.description());
        item = itemRepository.save(item);

        createAudit(AuditActionType.CREATE, "Item", item.getId(), outlet);

        return itemMapper.toResponse(item);
    }

    @Transactional
    public ItemResponse updateItem(UUID itemId, ItemRequest request) {
        Item item = itemRepository.findById(itemId)
                .orElseThrow(() -> new IllegalArgumentException("Item not found: " + itemId));

        item.setName(request.name());
        item.setCode(request.code());
        item.setCategory(request.category());
        item.setDescription(request.description());
        item.setBaseUnit(request.baseUnit());
        item = itemRepository.save(item);

        createAudit(AuditActionType.UPDATE, "Item", item.getId(), item.getOutlet());

        return itemMapper.toResponse(item);
    }

    @Transactional
    public void deactivateItem(UUID itemId) {
        Item item = itemRepository.findById(itemId)
                .orElseThrow(() -> new IllegalArgumentException("Item not found: " + itemId));

        item.setActive(false);
        itemRepository.save(item);

        createAudit(AuditActionType.DELETE, "Item", item.getId(), item.getOutlet());
    }

    @Transactional(readOnly = true)
    public Page<ItemResponse> listActiveItems(Pageable pageable) {
        return itemRepository.findByIsActiveTrueOrderByCreatedAtDesc(pageable)
                .map(itemMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public ItemResponse getItem(UUID itemId) {
        Item item = itemRepository.findById(itemId)
                .orElseThrow(() -> new IllegalArgumentException("Item not found: " + itemId));
        return itemMapper.toResponse(item);
    }

    @Transactional(readOnly = true)
    public ItemResponse getItemByCode(UUID outletId, String code) {
        Item item = itemRepository.findByOutletIdAndCodeAndIsActiveTrue(outletId, code)
                .orElseThrow(() -> new IllegalArgumentException("Item with code '" + code + "' not found for outlet " + outletId));
        return itemMapper.toResponse(item);
    }

    private void createAudit(AuditActionType actionType, String entityType, UUID entityId, Outlet outlet) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        AuditRecord audit = AuditRecord.create(null, outlet, actionType, entityType, entityId, null, null, null);
        auditRecordRepository.save(audit);
    }
}
