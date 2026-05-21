package com.omnistock.shared.service;

import java.util.List;
import java.util.UUID;

public interface ItemQueryService {
    List<ItemDetail> getActiveItemsForOutlet(UUID outletId);
    String getItemName(UUID itemId);
    String getItemBaseUnit(UUID itemId);

    record ItemDetail(UUID id, String name, String code, String baseUnit) {}
}
