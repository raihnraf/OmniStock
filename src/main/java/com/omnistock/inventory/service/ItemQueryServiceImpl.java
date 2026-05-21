package com.omnistock.inventory.service;

import com.omnistock.inventory.domain.Item;
import com.omnistock.inventory.repository.ItemRepository;
import com.omnistock.shared.service.ItemQueryService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class ItemQueryServiceImpl implements ItemQueryService {

    private final ItemRepository itemRepository;

    public ItemQueryServiceImpl(ItemRepository itemRepository) {
        this.itemRepository = itemRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ItemDetail> getActiveItemsForOutlet(UUID outletId) {
        return itemRepository.findByOutletIdAndIsActiveTrue(outletId).stream()
            .map(item -> new ItemDetail(item.getId(), item.getName(), item.getCode(), item.getBaseUnit()))
            .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public String getItemName(UUID itemId) {
        return itemRepository.findById(itemId)
            .map(Item::getName)
            .orElse("Unknown");
    }

    @Override
    @Transactional(readOnly = true)
    public String getItemBaseUnit(UUID itemId) {
        return itemRepository.findById(itemId)
            .map(Item::getBaseUnit)
            .orElseThrow(() -> new IllegalArgumentException("Item not found: " + itemId));
    }
}
