package com.stylenest.stylenest_backend.service.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.stylenest.stylenest_backend.entity.Category;
import com.stylenest.stylenest_backend.entity.Product;
import com.stylenest.stylenest_backend.entity.ProductImage;
import com.stylenest.stylenest_backend.enums.Gender;
import com.stylenest.stylenest_backend.repository.ProductImageRepository;
import com.stylenest.stylenest_backend.repository.ProductRepository;
import com.stylenest.stylenest_backend.service.ProductFeedService;
import com.stylenest.stylenest_backend.service.ProductThumbnailResolver;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ProductFeedServiceImpl implements ProductFeedService {

    private static final Logger log = LoggerFactory.getLogger(ProductFeedServiceImpl.class);

    private static final int MAX_ADDITIONAL_IMAGES = 10;

    private final ProductRepository productRepository;
    private final ProductImageRepository productImageRepository;
    private final ProductThumbnailResolver productThumbnailResolver;

    @Value("${app.frontend.url:https://stylenestfashion.com}")
    private String frontendBaseUrl;

    @Value("${app.backend.url:https://api.stylenestfashion.com}")
    private String backendBaseUrl;

    @Override
    @Transactional(readOnly = true)
    public String generateMetaCatalogXml() {
        log.info("Generating Meta/Google XML product catalog feed");
        List<Product> products = productRepository.findByActiveTrue();

        List<Long> productIds = products.stream()
                .filter(p -> p != null && p.getId() != null)
                .map(Product::getId)
                .toList();

        // Batched lookups (one query each, not per-product) for the exact
        // same primary image the storefront shows (ProductThumbnailResolver
        // -- reused, not reimplemented) plus every image so the rest of
        // that same color's photo set can fill additional_image_link.
        Map<Long, String> thumbnailByProduct = productThumbnailResolver.resolve(productIds);
        Map<Long, List<ProductImage>> imagesByProduct = productIds.isEmpty()
                ? Map.of()
                : productImageRepository
                        .findByProductIdInOrderByProductIdAscColorAscDisplayOrderAsc(productIds)
                        .stream()
                        .collect(Collectors.groupingBy(img -> img.getProduct().getId()));

        StringBuilder xml = new StringBuilder(16384);
        xml.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        xml.append("<rss xmlns:g=\"http://base.google.com/ns/1.0\" version=\"2.0\">\n");
        xml.append("  <channel>\n");
        xml.append("    <title>StyleNest Fashion Product Catalog</title>\n");
        xml.append("    <link>").append(escapeXml(frontendBaseUrl)).append("</link>\n");
        xml.append("    <description>StyleNest Fashion Official Live Product Catalog Feed for Meta Commerce and Google Shopping</description>\n");

        int itemCount = 0;
        int skippedNoImage = 0;

        for (Product p : products) {
            if (p == null || p.getId() == null) {
                continue;
            }

            String rawThumbnail = thumbnailByProduct.get(p.getId());
            if (rawThumbnail == null || rawThumbnail.isBlank()) {
                // No real photo for this product -- skip it rather than
                // fall back to a logo URL that doesn't even resolve (404),
                // which would get every item in the feed rejected by Meta.
                skippedNoImage++;
                continue;
            }

            String id = p.getSku() != null && !p.getSku().isBlank() ? p.getSku().trim() : String.valueOf(p.getId());
            String title = p.getName() != null ? p.getName().trim() : "StyleNest Apparel Item";
            String description = p.getDescription() != null && !p.getDescription().isBlank()
                    ? p.getDescription().trim()
                    : (p.getShortDescription() != null && !p.getShortDescription().isBlank() ? p.getShortDescription().trim() : title);

            String link = p.getSlug() != null && !p.getSlug().isBlank()
                    ? frontendBaseUrl + "/products/" + p.getSlug().trim()
                    : frontendBaseUrl + "/products/" + p.getId();

            String imageLink = toAbsoluteImageUrl(rawThumbnail);
            List<String> additionalImageLinks = resolveAdditionalImageLinks(
                    imagesByProduct.getOrDefault(p.getId(), List.of()), rawThumbnail);

            String categoryName = p.getCategory() != null && p.getCategory().getName() != null
                    ? p.getCategory().getName().trim()
                    : "Apparel";

            BigDecimal regularPrice = p.getPrice() != null ? p.getPrice() : BigDecimal.ZERO;
            BigDecimal salePrice = p.getDiscountPrice();

            itemCount++;
            xml.append("    <item>\n");
            xml.append("      <g:id>").append(escapeXml(id)).append("</g:id>\n");
            xml.append("      <g:title><![CDATA[").append(sanitizeCdata(title)).append("]]></g:title>\n");
            xml.append("      <g:description><![CDATA[").append(sanitizeCdata(description)).append("]]></g:description>\n");
            xml.append("      <g:link>").append(escapeXml(link)).append("</g:link>\n");
            xml.append("      <g:image_link>").append(escapeXml(imageLink)).append("</g:image_link>\n");
            for (String additional : additionalImageLinks) {
                xml.append("      <g:additional_image_link>").append(escapeXml(additional)).append("</g:additional_image_link>\n");
            }
            xml.append("      <g:brand>StyleNest Fashion</g:brand>\n");
            xml.append("      <g:condition>new</g:condition>\n");
            xml.append("      <g:availability>in stock</g:availability>\n");
            xml.append("      <g:price>").append(formatPrice(regularPrice)).append(" INR</g:price>\n");

            if (salePrice != null && salePrice.compareTo(BigDecimal.ZERO) > 0 && salePrice.compareTo(regularPrice) < 0) {
                xml.append("      <g:sale_price>").append(formatPrice(salePrice)).append(" INR</g:sale_price>\n");
            }

            xml.append("      <g:google_product_category>Apparel &amp; Accessories &gt; Clothing</g:google_product_category>\n");
            xml.append("      <g:product_type><![CDATA[").append(sanitizeCdata(categoryName)).append("]]></g:product_type>\n");

            // Google Merchant & Meta Commerce apparel requirements
            xml.append("      <g:identifier_exists>no</g:identifier_exists>\n");
            xml.append("      <g:age_group>adult</g:age_group>\n");
            xml.append("      <g:gender>").append(resolveGoogleGender(p.getCategory())).append("</g:gender>\n");

            if (p.getShippingWeightGrams() != null && p.getShippingWeightGrams().compareTo(BigDecimal.ZERO) > 0) {
                xml.append("      <g:shipping_weight>").append(p.getShippingWeightGrams().intValue()).append(" g</g:shipping_weight>\n");
            } else {
                xml.append("      <g:shipping_weight>350 g</g:shipping_weight>\n");
            }

            xml.append("    </item>\n");
        }

        xml.append("  </channel>\n");
        xml.append("</rss>\n");

        log.info("Meta/Google catalog feed generated: {} item(s) included, {} skipped for having no product image",
                itemCount, skippedNoImage);

        return xml.toString();
    }

    // Callers must only pass a non-blank URL (a missing image means the
    // product is skipped from the feed entirely -- see generateMetaCatalogXml
    // -- never a fallback placeholder here).
    private String toAbsoluteImageUrl(String rawUrl) {
        String trimmed = rawUrl.trim();
        if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            return trimmed;
        }
        if (trimmed.startsWith("/")) {
            return backendBaseUrl + trimmed;
        }
        return backendBaseUrl + "/" + trimmed;
    }

    /**
     * The rest of the same photo set as the chosen primary thumbnail: finds
     * which color that thumbnail belongs to (by matching its raw URL among
     * this product's images, already fetched in one batched query) and
     * returns every other image of that same color, in display order,
     * capped at Meta/Google's additional_image_link limit.
     */
    private List<String> resolveAdditionalImageLinks(List<ProductImage> productImages, String rawThumbnail) {
        if (productImages.isEmpty()) {
            return List.of();
        }

        String thumbnailColor = productImages.stream()
                .filter(img -> rawThumbnail.equals(img.getImageUrl()))
                .map(ProductImage::getColor)
                .findFirst()
                .orElse(null);

        if (thumbnailColor == null) {
            return List.of();
        }

        List<String> additional = new ArrayList<>();
        for (ProductImage img : productImages) {
            if (!thumbnailColor.equals(img.getColor()) || rawThumbnail.equals(img.getImageUrl())) {
                continue;
            }
            additional.add(toAbsoluteImageUrl(img.getImageUrl()));
            if (additional.size() == MAX_ADDITIONAL_IMAGES) {
                break;
            }
        }
        return additional;
    }

    private String resolveGoogleGender(Category category) {
        if (category == null || category.getGender() == null) {
            return "unisex";
        }
        return switch (category.getGender()) {
            case MEN -> "male";
            case WOMEN -> "female";
            default -> "unisex";
        };
    }

    private String formatPrice(BigDecimal price) {
        if (price == null) {
            return "0.00";
        }
        return price.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    private String escapeXml(String text) {
        if (text == null) return "";
        return text.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&apos;");
    }

    private String sanitizeCdata(String text) {
        if (text == null) return "";
        // Strip out existing CDATA end markers to avoid malformed XML
        return text.replace("]]>", "]]&gt;");
    }
}
