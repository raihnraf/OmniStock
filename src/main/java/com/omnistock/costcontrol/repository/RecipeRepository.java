package com.omnistock.costcontrol.repository;

import com.omnistock.costcontrol.domain.Recipe;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RecipeRepository extends JpaRepository<Recipe, UUID> {

    Page<Recipe> findByOutletIdAndIsActiveTrue(UUID outletId, Pageable pageable);

    Optional<Recipe> findByIdAndOutletIdAndIsActiveTrue(UUID id, UUID outletId);

    @Query("SELECT DISTINCT r FROM Recipe r JOIN r.lineItems li WHERE li.itemId IN :itemIds AND r.isActive = true")
    List<Recipe> findByItemIdInAndIsActiveTrue(@Param("itemIds") List<UUID> itemIds);
}
