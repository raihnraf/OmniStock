package com.omnistock.costcontrol.service;

import com.omnistock.costcontrol.domain.SalesEntry;
import com.omnistock.costcontrol.dto.SalesEntryRequest;
import com.omnistock.costcontrol.dto.SalesEntryResponse;
import com.omnistock.costcontrol.mapper.RecipeMapper;
import com.omnistock.costcontrol.mapper.SalesEntryMapper;
import com.omnistock.costcontrol.repository.RecipeRepository;
import com.omnistock.costcontrol.repository.SalesEntryRepository;
import com.omnistock.shared.repository.OutletRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
public class SalesEntryService {

    private final SalesEntryRepository salesEntryRepository;
    private final RecipeRepository recipeRepository;
    private final SalesEntryMapper salesEntryMapper;
    private final RecipeMapper recipeMapper;
    private final OutletRepository outletRepository;

    public SalesEntryService(SalesEntryRepository salesEntryRepository,
                             RecipeRepository recipeRepository,
                             SalesEntryMapper salesEntryMapper,
                             RecipeMapper recipeMapper,
                             OutletRepository outletRepository) {
        this.salesEntryRepository = salesEntryRepository;
        this.recipeRepository = recipeRepository;
        this.salesEntryMapper = salesEntryMapper;
        this.recipeMapper = recipeMapper;
        this.outletRepository = outletRepository;
    }

    @Transactional
    public SalesEntryResponse createEntry(UUID outletId, SalesEntryRequest request) {
        outletRepository.findByIdAndIsActiveTrue(outletId)
            .orElseThrow(() -> new IllegalArgumentException("Outlet not found: " + outletId));

        recipeRepository.findByIdAndOutletIdAndIsActiveTrue(request.recipeId(), outletId)
            .orElseThrow(() -> new IllegalArgumentException("Recipe not found: " + request.recipeId()));

        SalesEntry entry = SalesEntry.create(
            outletId,
            request.recipeId(),
            request.quantitySold(),
            request.saleDate()
        );

        entry = salesEntryRepository.save(entry);

        var recipe = recipeRepository.getReferenceById(request.recipeId());
        var baseResponse = salesEntryMapper.toResponse(entry);
        return new SalesEntryResponse(
            baseResponse.id(),
            baseResponse.outletId(),
            baseResponse.recipeId(),
            recipe.getName(),
            baseResponse.quantitySold(),
            baseResponse.saleDate(),
            baseResponse.createdAt()
        );
    }

    @Transactional(readOnly = true)
    public Page<SalesEntryResponse> getEntriesByOutletAndDateRange(UUID outletId, LocalDate start, LocalDate end, Pageable pageable) {
        Page<SalesEntry> entries = salesEntryRepository.findByOutletIdAndSaleDateBetween(outletId, start, end, pageable);
        return entries.map(entry -> {
                var baseResponse = salesEntryMapper.toResponse(entry);
                var recipe = recipeRepository.getReferenceById(entry.getRecipeId());
                return new SalesEntryResponse(
                    baseResponse.id(),
                    baseResponse.outletId(),
                    baseResponse.recipeId(),
                    recipe.getName(),
                    baseResponse.quantitySold(),
                    baseResponse.saleDate(),
                    baseResponse.createdAt()
                );
            });
    }
}
