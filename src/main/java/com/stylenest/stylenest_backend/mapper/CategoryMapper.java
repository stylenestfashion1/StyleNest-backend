package com.stylenest.stylenest_backend.mapper;

import java.util.List;

import org.springframework.stereotype.Component;

import com.stylenest.stylenest_backend.dto.category.CategoryRequest;
import com.stylenest.stylenest_backend.dto.category.CategoryResponse;
import com.stylenest.stylenest_backend.entity.Category;

@Component
public class CategoryMapper {

    public Category toEntity(CategoryRequest request) {

        return Category.builder()
                .name(request.getName())
                .description(request.getDescription())
                .imageUrl(request.getImageUrl())
                .gender(request.getGender())
                .active(request.getActive())
                .build();
    }

    public CategoryResponse toResponse(Category category) {
        return toResponse(category, true);
    }

    public CategoryResponse toResponse(Category category, boolean includeSubcategories) {
        Category parent = category.getParent();
        List<CategoryResponse> subs = null;
        if (includeSubcategories && category.getSubcategories() != null && !category.getSubcategories().isEmpty()) {
            subs = category.getSubcategories().stream()
                    .filter(c -> Boolean.TRUE.equals(c.getActive()))
                    .map(c -> toResponse(c, false))
                    .toList();
        }

        return CategoryResponse.builder()
                .id(category.getId())
                .name(category.getName())
                .slug(category.getSlug())
                .description(category.getDescription())
                .imageUrl(category.getImageUrl())
                .gender(category.getGender())
                .active(category.getActive())
                .parentId(parent != null ? parent.getId() : null)
                .parentName(parent != null ? parent.getName() : null)
                .parentSlug(parent != null ? parent.getSlug() : null)
                .subcategories(subs)
                .createdAt(category.getCreatedAt())
                .updatedAt(category.getUpdatedAt())
                .build();
    }

    public void updateEntity(Category category, CategoryRequest request) {

        category.setName(request.getName());
        category.setDescription(request.getDescription());
        category.setImageUrl(request.getImageUrl());
        category.setGender(request.getGender());
        category.setActive(request.getActive());

    }

}