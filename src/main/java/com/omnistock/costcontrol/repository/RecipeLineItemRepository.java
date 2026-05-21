package com.omnistock.costcontrol.repository;

import com.omnistock.costcontrol.domain.RecipeLineItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface RecipeLineItemRepository extends JpaRepository<RecipeLineItem, UUID> {

    List<RecipeLineItem> findByRecipeId(UUID recipeId);

    List<RecipeLineItem> findByItemId(UUID itemId);
}
