package com.omnistock.costcontrol.repository;

import com.omnistock.costcontrol.domain.SalesEntry;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface SalesEntryRepository extends JpaRepository<SalesEntry, UUID> {

    List<SalesEntry> findByOutletIdAndSaleDateBetween(UUID outletId, LocalDate start, LocalDate end);

    List<SalesEntry> findByOutletIdAndRecipeIdAndSaleDateBetween(UUID outletId, UUID recipeId, LocalDate start, LocalDate end);
}
