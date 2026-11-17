package com.stylenest.stylenest_backend.service.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.util.List;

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
import com.stylenest.stylenest_backend.repository.ProductRepository;

@ExtendWith(MockitoExtension.class)
class ProductFeedServiceTest {

    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private ProductFeedServiceImpl productFeedService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(productFeedService, "frontendBaseUrl", "https://stylenestfashion.com");
        ReflectionTestUtils.setField(productFeedService, "backendBaseUrl", "https://api.stylenestfashion.com");
    }

    @Test
    @DisplayName("Should generate valid Meta/Google RSS XML feed with all product fields")
    void testGenerateMetaCatalogXml_Success() {
        Category category = Category.builder()
                .id(1L)
                .name("Designer Kurti")
                .build();

        Product product = Product.builder()
                .id(101L)
                .name("Floral Embroidered Anarkali Kurti")
                .slug("floral-embroidered-anarkali-kurti")
                .sku("STN-ANK-001")
                .description("Handcrafted festive anarkali kurti in pure georgette.")
                .productimageUrl("/uploads/products/anarkali-1.jpg")
                .price(new BigDecimal("2999.00"))
                .discountPrice(new BigDecimal("1999.00"))
                .shippingWeightGrams(new BigDecimal("450"))
                .active(true)
                .category(category)
                .build();

        when(productRepository.findByActiveTrue()).thenReturn(List.of(product));

        String xml = productFeedService.generateMetaCatalogXml();

        assertNotNull(xml);
        assertTrue(xml.startsWith("<?xml version=\"1.0\" encoding=\"UTF-8\"?>"));
        assertTrue(xml.contains("<rss xmlns:g=\"http://base.google.com/ns/1.0\" version=\"2.0\">"));
        assertTrue(xml.contains("<title>StyleNest Fashion Product Catalog</title>"));

        // Item fields
        assertTrue(xml.contains("<g:id>STN-ANK-001</g:id>"));
        assertTrue(xml.contains("<g:title><![CDATA[Floral Embroidered Anarkali Kurti]]></g:title>"));
        assertTrue(xml.contains("<g:link>https://stylenestfashion.com/product/floral-embroidered-anarkali-kurti</g:link>"));
        assertTrue(xml.contains("<g:image_link>https://api.stylenestfashion.com/uploads/products/anarkali-1.jpg</g:image_link>"));
        assertTrue(xml.contains("<g:brand>StyleNest Fashion</g:brand>"));
        assertTrue(xml.contains("<g:condition>new</g:condition>"));
        assertTrue(xml.contains("<g:availability>in stock</g:availability>"));
        assertTrue(xml.contains("<g:price>2999.00 INR</g:price>"));
        assertTrue(xml.contains("<g:sale_price>1999.00 INR</g:sale_price>"));
        assertTrue(xml.contains("<g:product_type><![CDATA[Designer Kurti]]></g:product_type>"));
        assertTrue(xml.contains("<g:shipping_weight>450 g</g:shipping_weight>"));
    }

    @Test
    @DisplayName("Should handle empty products gracefully")
    void testGenerateMetaCatalogXml_Empty() {
        when(productRepository.findByActiveTrue()).thenReturn(List.of());

        String xml = productFeedService.generateMetaCatalogXml();

        assertNotNull(xml);
        assertTrue(xml.contains("<channel>"));
        assertTrue(xml.contains("</channel>"));
        assertFalse(xml.contains("<item>"));
    }
}
