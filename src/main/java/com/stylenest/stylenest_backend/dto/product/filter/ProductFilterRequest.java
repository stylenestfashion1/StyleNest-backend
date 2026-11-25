package com.stylenest.stylenest_backend.dto.product.filter;

import java.math.BigDecimal;

import com.stylenest.stylenest_backend.enums.Gender;

import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProductFilterRequest {

    private String keyword;

    private Long categoryId;

    private Gender gender;

    private String color;

    private String size;

    private BigDecimal minPrice;

    private BigDecimal maxPrice;

    private Boolean featured;

    private Boolean trending;

    private Boolean active;

    // True -> only products with an active discount (discountPrice set and
    // lower than price). Never false-to-exclude -- omitted/null means no
    // filtering on sale status at all, same convention as featured/trending.
    private Boolean onSale;


    @Builder.Default
    private Integer page = 0;

    @Builder.Default
    private Integer sizePerPage = 12;

    @Builder.Default
    private String sortBy = "createdAt";

    @Builder.Default
    private String direction = "desc";
}