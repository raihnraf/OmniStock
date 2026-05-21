package com.omnistock.procurement.service;

import com.omnistock.procurement.domain.GoodsReceipt;
import com.omnistock.procurement.domain.GoodsReceiptLineItem;
import com.omnistock.procurement.repository.GoodsReceiptLineItemRepository;
import com.omnistock.procurement.repository.GoodsReceiptRepository;
import com.omnistock.shared.service.PurchaseQueryService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class PurchaseQueryServiceImpl implements PurchaseQueryService {

    private final GoodsReceiptRepository goodsReceiptRepository;
    private final GoodsReceiptLineItemRepository goodsReceiptLineItemRepository;

    public PurchaseQueryServiceImpl(GoodsReceiptRepository goodsReceiptRepository,
                                    GoodsReceiptLineItemRepository goodsReceiptLineItemRepository) {
        this.goodsReceiptRepository = goodsReceiptRepository;
        this.goodsReceiptLineItemRepository = goodsReceiptLineItemRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public BigDecimal getTotalPurchaseValue(UUID outletId, LocalDate start, LocalDate end) {
        Instant startInstant = start.atStartOfDay(ZoneOffset.UTC).toInstant();
        Instant endInstant = end.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant();

        List<GoodsReceipt> receipts = goodsReceiptRepository
            .findByOutletIdAndCreatedAtBetween(outletId, startInstant, endInstant);

        BigDecimal total = BigDecimal.ZERO;
        for (GoodsReceipt receipt : receipts) {
            List<GoodsReceiptLineItem> lineItems = goodsReceiptLineItemRepository
                .findByGoodsReceiptId(receipt.getId());
            for (GoodsReceiptLineItem line : lineItems) {
                if (line.getActualQuantity() != null && line.getActualUnitCost() != null) {
                    total = total.add(line.getActualQuantity().multiply(line.getActualUnitCost()));
                }
            }
        }
        return total;
    }

    @Override
    @Transactional(readOnly = true)
    public Map<UUID, BigDecimal> getPurchaseValueByItem(UUID outletId, LocalDate start, LocalDate end) {
        Instant startInstant = start.atStartOfDay(ZoneOffset.UTC).toInstant();
        Instant endInstant = end.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant();

        List<GoodsReceipt> receipts = goodsReceiptRepository
            .findByOutletIdAndCreatedAtBetween(outletId, startInstant, endInstant);

        Map<UUID, BigDecimal> byItem = new HashMap<>();
        for (GoodsReceipt receipt : receipts) {
            List<GoodsReceiptLineItem> lineItems = goodsReceiptLineItemRepository
                .findByGoodsReceiptId(receipt.getId());
            for (GoodsReceiptLineItem line : lineItems) {
                if (line.getActualQuantity() != null && line.getActualUnitCost() != null) {
                    BigDecimal value = line.getActualQuantity().multiply(line.getActualUnitCost());
                    byItem.merge(line.getItemId(), value, BigDecimal::add);
                }
            }
        }
        return byItem;
    }
}
