package com.omnistock.costcontrol.mapper;

import com.omnistock.costcontrol.domain.Recipe;
import com.omnistock.costcontrol.domain.RecipeLineItem;
import com.omnistock.costcontrol.domain.SalesEntry;
import com.omnistock.costcontrol.dto.*;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
public interface RecipeMapper {

    @Mapping(target = "totalCost", ignore = true)
    @Mapping(target = "foodCostPercentage", ignore = true)
    @Mapping(target = "margin", ignore = true)
    @Mapping(target = "recommendedSellingPrice", ignore = true)
    @Mapping(target = "lineItems", ignore = true)
    RecipeResponse toResponse(Recipe recipe);

    List<RecipeResponse> toResponseList(List<Recipe> recipes);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "active", ignore = true)
    @Mapping(target = "lineItems", ignore = true)
    Recipe toEntity(RecipeRequest request);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "recipe", ignore = true)
    @Mapping(target = "active", ignore = true)
    RecipeLineItem toLineItemEntity(RecipeLineItemRequest request);

    @Mapping(target = "itemName", ignore = true)
    @Mapping(target = "unitCost", ignore = true)
    @Mapping(target = "lineCost", ignore = true)
    RecipeLineItemResponse toLineItemResponse(RecipeLineItem lineItem);

    List<RecipeLineItemResponse> toLineItemResponseList(List<RecipeLineItem> lineItems);

    @Mapping(target = "recipeName", ignore = true)
    SalesEntryResponse toSalesResponse(SalesEntry salesEntry);
}
