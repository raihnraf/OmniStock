package com.omnistock.costcontrol.repository;

import com.omnistock.costcontrol.domain.SalesEntry;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface DashboardRepository extends JpaRepository<SalesEntry, UUID> {

    @Query(value = """
        SELECT DATE(sm.created_at) as date,
               SUM(sm.quantity * sm.unit_cost) as totalCost
        FROM stock_movements sm
        WHERE sm.outlet_id = :outletId
          AND sm.movement_type IN ('STOCK_OUT', 'WASTE', 'ADJUSTMENT')
          AND sm.created_at BETWEEN :start AND :end
        GROUP BY DATE(sm.created_at)
        ORDER BY date
        """, nativeQuery = true)
    List<Object[]> getDailyStockOutCost(@Param("outletId") UUID outletId,
                                         @Param("start") Instant start,
                                         @Param("end") Instant end);

    @Query(value = """
        SELECT DATE(gr.created_at) as date,
               SUM(grli.actual_quantity * grli.actual_unit_cost) as totalValue,
               COUNT(DISTINCT gr.id) as receiptCount
        FROM goods_receipt gr
        JOIN goods_receipt_line_item grli ON grli.goods_receipt_id = gr.id
        WHERE gr.outlet_id = :outletId
          AND gr.created_at BETWEEN :start AND :end
        GROUP BY DATE(gr.created_at)
        ORDER BY date
        """, nativeQuery = true)
    List<Object[]> getDailyPurchaseTrend(@Param("outletId") UUID outletId,
                                          @Param("start") Instant start,
                                          @Param("end") Instant end);

    @Query(value = """
        SELECT oi.item_id, i.name, i.code,
               SUM(oi.variance) as varianceQty,
               SUM(oi.variance_value) as varianceValue
        FROM opname_items oi
        JOIN items i ON i.id = oi.item_id
        JOIN opname_sessions os ON os.id = oi.opname_session_id
        WHERE os.outlet_id = :outletId
          AND os.submitted_at BETWEEN :start AND :end
        GROUP BY oi.item_id, i.name, i.code
        ORDER BY ABS(SUM(oi.variance_value)) DESC
        LIMIT :limit
        """, nativeQuery = true)
    List<Object[]> getTopWastedItems(@Param("outletId") UUID outletId,
                                      @Param("start") Instant start,
                                      @Param("end") Instant end,
                                      @Param("limit") int limit);
}
