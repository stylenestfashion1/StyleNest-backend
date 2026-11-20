package com.stylenest.stylenest_backend.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.stylenest.stylenest_backend.dto.category.CategoryRequest;
import com.stylenest.stylenest_backend.dto.category.CategoryResponse;
import com.stylenest.stylenest_backend.entity.Category;
import com.stylenest.stylenest_backend.enums.Gender;
import com.stylenest.stylenest_backend.exception.ResourceNotFoundException;
import com.stylenest.stylenest_backend.mapper.CategoryMapper;
import com.stylenest.stylenest_backend.repository.CategoryRepository;
import com.stylenest.stylenest_backend.repository.ProductRepository;

@ExtendWith(MockitoExtension.class)
class CategoryServiceImplTest {

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private ProductRepository productRepository;

    private final CategoryMapper categoryMapper = new CategoryMapper();

    private CategoryServiceImpl newService() {
        return new CategoryServiceImpl(categoryRepository, categoryMapper, productRepository);
    }

    @Test
    void createCategory_withParent_success() {
        CategoryServiceImpl service = newService();

        Category parent = Category.builder()
                .id(100L)
                .name("Winter")
                .slug("men-winter")
                .gender(Gender.MEN)
                .build();

        CategoryRequest request = CategoryRequest.builder()
                .name("Sweatshirts")
                .gender(Gender.MEN)
                .parentId(100L)
                .active(true)
                .build();

        when(categoryRepository.existsByNameAndGender("Sweatshirts", Gender.MEN)).thenReturn(false);
        when(categoryRepository.findById(100L)).thenReturn(Optional.of(parent));
        when(categoryRepository.save(any(Category.class))).thenAnswer(invocation -> {
            Category c = invocation.getArgument(0);
            c.setId(101L);
            return c;
        });

        CategoryResponse response = service.createCategory(request);

        assertThat(response.getId()).isEqualTo(101L);
        assertThat(response.getName()).isEqualTo("Sweatshirts");
        assertThat(response.getParentId()).isEqualTo(100L);
        assertThat(response.getParentName()).isEqualTo("Winter");
        assertThat(response.getParentSlug()).isEqualTo("men-winter");
    }

    @Test
    void createCategory_withGenderMismatchParent_throwsIllegalArgument() {
        CategoryServiceImpl service = newService();

        Category parent = Category.builder()
                .id(100L)
                .name("Winter")
                .slug("women-winter")
                .gender(Gender.WOMEN)
                .build();

        CategoryRequest request = CategoryRequest.builder()
                .name("Sweatshirts")
                .gender(Gender.MEN)
                .parentId(100L)
                .active(true)
                .build();

        when(categoryRepository.existsByNameAndGender("Sweatshirts", Gender.MEN)).thenReturn(false);
        when(categoryRepository.findById(100L)).thenReturn(Optional.of(parent));

        assertThatThrownBy(() -> service.createCategory(request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("must match parent category gender");
    }

    @Test
    void deleteCategory_withSubcategories_throwsIllegalState() {
        CategoryServiceImpl service = newService();

        Category parent = Category.builder()
                .id(100L)
                .name("Winter")
                .slug("men-winter")
                .gender(Gender.MEN)
                .build();

        when(categoryRepository.findById(100L)).thenReturn(Optional.of(parent));
        when(categoryRepository.existsByParent(parent)).thenReturn(true);

        assertThatThrownBy(() -> service.deleteCategory(100L))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Cannot delete category while subcategories are assigned");
    }

    @Test
    void getCategoryBySlug_found_returnsResponse() {

        CategoryServiceImpl service = newService();

        Category category = Category.builder()
                .id(7L).name("Kurti").slug("women-kurti").gender(Gender.WOMEN).build();

        when(categoryRepository.findBySlug("women-kurti")).thenReturn(Optional.of(category));

        CategoryResponse response = service.getCategoryBySlug("women-kurti");

        assertThat(response.getId()).isEqualTo(7L);
        assertThat(response.getSlug()).isEqualTo("women-kurti");
    }

    @Test
    void getCategoryBySlug_notFound_throwsResourceNotFound() {

        CategoryServiceImpl service = newService();

        when(categoryRepository.findBySlug("does-not-exist")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getCategoryBySlug("does-not-exist"))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
