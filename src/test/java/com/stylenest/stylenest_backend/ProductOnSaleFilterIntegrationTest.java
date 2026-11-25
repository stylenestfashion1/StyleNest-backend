package com.stylenest.stylenest_backend;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.stylenest.stylenest_backend.entity.Category;
import com.stylenest.stylenest_backend.entity.Product;
import com.stylenest.stylenest_backend.enums.Gender;
import com.stylenest.stylenest_backend.repository.CategoryRepository;
import com.stylenest.stylenest_backend.repository.ProductRepository;

/**
 * The /sale storefront page (see Sale.jsx) used to only fetch each gender's
 * 48 newest products and filter client-side for a discount -- any on-sale
 * product outside that top-48 slice silently never appeared. Fixed by
 * filtering server-side instead (ProductFilterRequest.onSale ->
 * ProductSpecification), which this test covers directly against a real
 * DB/specification, not a mocked one (JPA Criteria predicates aren't
 * meaningfully mockable).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ProductOnSaleFilterIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private ProductRepository productRepository;

    private Long onSaleId;
    private Long notOnSaleId;
    private Long badDiscountDataId;

    @BeforeEach
    void setUp() {

        Category category = categoryRepository.save(
                Category.builder().gender(Gender.MEN).name("Sale Test Category").slug("sale-test-category").build());

        Product onSale = productRepository.save(
                Product.builder()
                        .name("Genuinely On Sale Shirt")
                        .slug("genuinely-on-sale-shirt")
                        .price(BigDecimal.valueOf(1999))
                        .discountPrice(BigDecimal.valueOf(1499))
                        .active(true)
                        .category(category)
                        .build());
        onSaleId = onSale.getId();

        Product notOnSale = productRepository.save(
                Product.builder()
                        .name("Regular Price Shirt")
                        .slug("regular-price-shirt")
                        .price(BigDecimal.valueOf(1999))
                        .active(true)
                        .category(category)
                        .build());
        notOnSaleId = notOnSale.getId();

        // A row that could only exist via a path that bypasses
        // ProductServiceImpl's own validation (direct DB write, data
        // migration, ...) -- the filter must still never treat it as "on
        // sale" the same way ProductPricingService.effectivePrice() would
        // never discount it either.
        Product badData = productRepository.save(
                Product.builder()
                        .name("Bad Discount Data Shirt")
                        .slug("bad-discount-data-shirt")
                        .price(BigDecimal.valueOf(1999))
                        .discountPrice(BigDecimal.valueOf(1999))
                        .active(true)
                        .category(category)
                        .build());
        badDiscountDataId = badData.getId();
    }

    @Test
    void search_onSaleTrue_returnsOnlyGenuinelyDiscountedProducts() throws Exception {

        mockMvc.perform(post("/api/products/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"onSale\":true,\"active\":true,\"page\":0,\"sizePerPage\":50}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[?(@.id == " + onSaleId + ")]").isNotEmpty())
                .andExpect(jsonPath("$.data.content[?(@.id == " + notOnSaleId + ")]").isEmpty())
                .andExpect(jsonPath("$.data.content[?(@.id == " + badDiscountDataId + ")]").isEmpty());
    }

    @Test
    void search_onSaleOmitted_returnsEveryProductRegardlessOfDiscount() throws Exception {

        mockMvc.perform(post("/api/products/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"active\":true,\"page\":0,\"sizePerPage\":50}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[?(@.id == " + onSaleId + ")]").isNotEmpty())
                .andExpect(jsonPath("$.data.content[?(@.id == " + notOnSaleId + ")]").isNotEmpty());
    }

    @Test
    void filterGet_onSaleTrue_returnsOnlyGenuinelyDiscountedProducts() throws Exception {

        // This is the actual endpoint the storefront /sale page (Sale.jsx)
        // calls -- GET /products/filter, separately wired with its own
        // @RequestParam list, not just the POST /search body above.
        mockMvc.perform(get("/api/products/filter")
                        .param("onSale", "true")
                        .param("active", "true")
                        .param("sizePerPage", "50"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[?(@.id == " + onSaleId + ")]").isNotEmpty())
                .andExpect(jsonPath("$.data.content[?(@.id == " + notOnSaleId + ")]").isEmpty())
                .andExpect(jsonPath("$.data.content[?(@.id == " + badDiscountDataId + ")]").isEmpty());
    }

    @Test
    void search_onSaleFalse_isTreatedAsNoFilterNotAnExclusion() throws Exception {

        // Same convention as featured/trending: false/omitted both mean "no
        // filtering on this flag" -- only an explicit true narrows results.
        mockMvc.perform(post("/api/products/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"onSale\":false,\"active\":true,\"page\":0,\"sizePerPage\":50}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[?(@.id == " + onSaleId + ")]").isNotEmpty())
                .andExpect(jsonPath("$.data.content[?(@.id == " + notOnSaleId + ")]").isNotEmpty());
    }
}
