package com.stylenest.stylenest_backend.service.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.stylenest.stylenest_backend.entity.Category;
import com.stylenest.stylenest_backend.entity.Product;
import com.stylenest.stylenest_backend.entity.ProductImage;
import com.stylenest.stylenest_backend.enums.Gender;
import com.stylenest.stylenest_backend.repository.ProductImageRepository;
import com.stylenest.stylenest_backend.repository.ProductRepository;
import com.stylenest.stylenest_backend.service.ProductThumbnailResolver;

@ExtendWith(MockitoExtension.class)
class ProductFeedServiceTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private ProductImageRepository productImageRepository;

    @Mock
    private ProductThumbnailResolver productThumbnailResolver;

    @InjectMocks
    private ProductFeedServiceImpl productFeedService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(productFeedService, "frontendBaseUrl", "https://stylenestfashion.com");
        ReflectionTestUtils.setField(productFeedService, "backendBaseUrl", "https://api.stylenestfashion.com");
    }

    private Product productWithId(long id, String name, String slug, BigDecimal price) {
        return Product.builder()
                .id(id)
                .name(name)
                .slug(slug)
                .price(price)
                .active(true)
                .build();
    }

    @Test
    @DisplayName("Should generate valid Meta/Google RSS XML feed with all product fields")
    void testGenerateMetaCatalogXml_Success() {
        Category category = Category.builder()
                .id(1L)
                .name("Designer Kurti")
                .gender(Gender.WOMEN)
                .build();

        Product product = Product.builder()
                .id(101L)
                .name("Floral Embroidered Anarkali Kurti")
                .slug("floral-embroidered-anarkali-kurti")
                .sku("STN-ANK-001")
                .description("Handcrafted festive anarkali kurti in pure georgette.")
                .price(new BigDecimal("2999.00"))
                .discountPrice(new BigDecimal("1999.00"))
                .shippingWeightGrams(new BigDecimal("450"))
                .active(true)
                .category(category)
                .build();

        when(productRepository.findByActiveTrue()).thenReturn(List.of(product));
        when(productThumbnailResolver.resolve(List.of(101L)))
                .thenReturn(Map.of(101L, "/uploads/products/anarkali-1.jpg"));
        when(productImageRepository.findByProductIdInOrderByProductIdAscColorAscDisplayOrderAsc(List.of(101L)))
                .thenReturn(List.of());

        String xml = productFeedService.generateMetaCatalogXml();

        assertNotNull(xml);
        assertTrue(xml.startsWith("<?xml version=\"1.0\" encoding=\"UTF-8\"?>"));
        assertTrue(xml.contains("<rss xmlns:g=\"http://base.google.com/ns/1.0\" version=\"2.0\">"));
        assertTrue(xml.contains("<title>StyleNest Fashion Product Catalog</title>"));

        // Item fields
        assertTrue(xml.contains("<g:id>STN-ANK-001</g:id>"));
        assertTrue(xml.contains("<g:title><![CDATA[Floral Embroidered Anarkali Kurti]]></g:title>"));
        assertTrue(xml.contains("<g:link>https://stylenestfashion.com/products/floral-embroidered-anarkali-kurti</g:link>"));
        assertTrue(xml.contains("<g:image_link>https://api.stylenestfashion.com/uploads/products/anarkali-1.jpg</g:image_link>"));
        assertFalse(xml.contains("<g:additional_image_link>"));
        assertTrue(xml.contains("<g:brand>StyleNest Fashion</g:brand>"));
        assertTrue(xml.contains("<g:condition>new</g:condition>"));
        assertTrue(xml.contains("<g:availability>in stock</g:availability>"));
        assertTrue(xml.contains("<g:price>2999.00 INR</g:price>"));
        assertTrue(xml.contains("<g:sale_price>1999.00 INR</g:sale_price>"));
        assertTrue(xml.contains("<g:product_type><![CDATA[Designer Kurti]]></g:product_type>"));
        assertTrue(xml.contains("<g:identifier_exists>no</g:identifier_exists>"));
        assertTrue(xml.contains("<g:age_group>adult</g:age_group>"));
        assertTrue(xml.contains("<g:gender>female</g:gender>"));
        assertTrue(xml.contains("<g:shipping_weight>450 g</g:shipping_weight>"));
    }

    @Test
    @DisplayName("Should never emit the old broken /product/ (singular) link path")
    void testGenerateMetaCatalogXml_NeverUsesSingularProductPath() {
        Product withSlug = productWithId(101L, "Floral Embroidered Anarkali Kurti",
                "floral-embroidered-anarkali-kurti", new BigDecimal("2999.00"));
        Product withoutSlug = productWithId(202L, "No Slug Item", null, new BigDecimal("499.00"));

        when(productRepository.findByActiveTrue()).thenReturn(List.of(withSlug, withoutSlug));
        when(productThumbnailResolver.resolve(List.of(101L, 202L))).thenReturn(Map.of(
                101L, "/uploads/products/anarkali-1.jpg",
                202L, "/uploads/products/no-slug.jpg"));
        when(productImageRepository.findByProductIdInOrderByProductIdAscColorAscDisplayOrderAsc(List.of(101L, 202L)))
                .thenReturn(List.of());

        String xml = productFeedService.generateMetaCatalogXml();

        assertTrue(xml.contains("<g:link>https://stylenestfashion.com/products/floral-embroidered-anarkali-kurti</g:link>"));
        assertTrue(xml.contains("<g:link>https://stylenestfashion.com/products/202</g:link>"));
        assertFalse(xml.contains("/product/"), "Feed must never contain the broken singular /product/ path");
    }

    @Test
    @DisplayName("Should list a product's other same-color images as additional_image_link, in order")
    void testGenerateMetaCatalogXml_MultipleImages_FillsAdditionalImageLinks() {
        Product product = productWithId(301L, "Striped Kurta", "striped-kurta", new BigDecimal("1299.00"));

        ProductImage primary = ProductImage.builder().id(1L).product(product).color("BLUE")
                .displayOrder(0).imageUrl("/uploads/products/striped-1.jpg").build();
        ProductImage second = ProductImage.builder().id(2L).product(product).color("BLUE")
                .displayOrder(1).imageUrl("/uploads/products/striped-2.jpg").build();
        ProductImage third = ProductImage.builder().id(3L).product(product).color("BLUE")
                .displayOrder(2).imageUrl("/uploads/products/striped-3.jpg").build();
        // A different color's images must never leak into this product's additional links.
        ProductImage otherColor = ProductImage.builder().id(4L).product(product).color("RED")
                .displayOrder(0).imageUrl("/uploads/products/striped-red-1.jpg").build();

        when(productRepository.findByActiveTrue()).thenReturn(List.of(product));
        when(productThumbnailResolver.resolve(List.of(301L)))
                .thenReturn(Map.of(301L, "/uploads/products/striped-1.jpg"));
        when(productImageRepository.findByProductIdInOrderByProductIdAscColorAscDisplayOrderAsc(List.of(301L)))
                .thenReturn(List.of(primary, second, third, otherColor));

        String xml = productFeedService.generateMetaCatalogXml();

        assertTrue(xml.contains("<g:image_link>https://api.stylenestfashion.com/uploads/products/striped-1.jpg</g:image_link>"));
        assertTrue(xml.contains("<g:additional_image_link>https://api.stylenestfashion.com/uploads/products/striped-2.jpg</g:additional_image_link>"));
        assertTrue(xml.contains("<g:additional_image_link>https://api.stylenestfashion.com/uploads/products/striped-3.jpg</g:additional_image_link>"));
        assertFalse(xml.contains("striped-red-1.jpg"), "A different color's images must not appear as this item's additional images");
        // The primary image itself must not be duplicated into additional_image_link.
        assertEquals(1, xml.split("striped-1.jpg", -1).length - 1);
    }

    @Test
    @DisplayName("Should cap additional_image_link at 10 entries")
    void testGenerateMetaCatalogXml_CapsAdditionalImagesAtTen() {
        Product product = productWithId(401L, "Many Photos Shirt", "many-photos-shirt", new BigDecimal("999.00"));

        List<ProductImage> images = new java.util.ArrayList<>();
        images.add(ProductImage.builder().id(1L).product(product).color("BLACK").displayOrder(0)
                .imageUrl("/uploads/products/photo-0.jpg").build());
        for (int i = 1; i <= 12; i++) {
            images.add(ProductImage.builder().id((long) (i + 1)).product(product).color("BLACK")
                    .displayOrder(i).imageUrl("/uploads/products/photo-" + i + ".jpg").build());
        }

        when(productRepository.findByActiveTrue()).thenReturn(List.of(product));
        when(productThumbnailResolver.resolve(List.of(401L)))
                .thenReturn(Map.of(401L, "/uploads/products/photo-0.jpg"));
        when(productImageRepository.findByProductIdInOrderByProductIdAscColorAscDisplayOrderAsc(List.of(401L)))
                .thenReturn(images);

        String xml = productFeedService.generateMetaCatalogXml();

        int additionalCount = xml.split("<g:additional_image_link>", -1).length - 1;
        assertEquals(10, additionalCount);
    }

    @Test
    @DisplayName("Should skip a product with no image entirely, never falling back to the logo")
    void testGenerateMetaCatalogXml_NoImage_SkipsProductEntirely() {
        Product withImage = productWithId(101L, "Has Photo", "has-photo", new BigDecimal("999.00"));
        Product withoutImage = productWithId(999L, "No Photo Yet", "no-photo-yet", new BigDecimal("499.00"));

        when(productRepository.findByActiveTrue()).thenReturn(List.of(withImage, withoutImage));
        // ProductThumbnailResolver.resolve() never puts an entry for a
        // product with no images at all -- simulate that faithfully rather
        // than mapping it to null.
        when(productThumbnailResolver.resolve(List.of(101L, 999L)))
                .thenReturn(Map.of(101L, "/uploads/products/has-photo.jpg"));
        when(productImageRepository.findByProductIdInOrderByProductIdAscColorAscDisplayOrderAsc(List.of(101L, 999L)))
                .thenReturn(List.of());

        String xml = productFeedService.generateMetaCatalogXml();

        assertTrue(xml.contains("<g:id>101</g:id>"));
        assertFalse(xml.contains("<g:id>999</g:id>"), "Product with no image must not appear in the feed at all");
        assertFalse(xml.contains("stylenest-logo"), "Feed must never fall back to the broken logo placeholder");
    }

    @Test
    @DisplayName("Should handle empty products gracefully")
    void testGenerateMetaCatalogXml_Empty() {
        when(productRepository.findByActiveTrue()).thenReturn(List.of());
        when(productThumbnailResolver.resolve(List.of())).thenReturn(Map.of());

        String xml = productFeedService.generateMetaCatalogXml();

        assertNotNull(xml);
        assertTrue(xml.contains("<channel>"));
        assertTrue(xml.contains("</channel>"));
        assertFalse(xml.contains("<item>"));
        assertFalse(xml.contains("stylenest-logo"));
    }
}
