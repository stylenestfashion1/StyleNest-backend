package com.stylenest.stylenest_backend.service.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.stylenest.stylenest_backend.entity.Product;
import com.stylenest.stylenest_backend.repository.ProductRepository;
import com.stylenest.stylenest_backend.service.ProductFeedService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ProductFeedServiceImpl implements ProductFeedService {

    private static final Logger log = LoggerFactory.getLogger(ProductFeedServiceImpl.class);

    private final ProductRepository productRepository;

    @Value("${app.frontend.url:https://stylenestfashion.com}")
    private String frontendBaseUrl;

    @Value("${app.backend.url:https://api.stylenestfashion.com}")
    private String backendBaseUrl;

    @Override
    @Transactional(readOnly = true)
    public String generateMetaCatalogXml() {
        log.info("Generating Meta/Google XML product catalog feed");
        List<Product> products = productRepository.findByActiveTrue();

        StringBuilder xml = new StringBuilder(16384);
        xml.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        xml.append("<rss xmlns:g=\"http://base.google.com/ns/1.0\" version=\"2.0\">\n");
        xml.append("  <channel>\n");
        xml.append("    <title>StyleNest Fashion Product Catalog</title>\n");
        xml.append("    <link>").append(escapeXml(frontendBaseUrl)).append("</link>\n");
        xml.append("    <description>StyleNest Fashion Official Live Product Catalog Feed for Meta Commerce and Google Shopping</description>\n");

        for (Product p : products) {
            if (p == null || p.getId() == null) {
                continue;
            }

            String id = p.getSku() != null && !p.getSku().isBlank() ? p.getSku().trim() : String.valueOf(p.getId());
            String title = p.getName() != null ? p.getName().trim() : "StyleNest Apparel Item";
            String description = p.getDescription() != null && !p.getDescription().isBlank()
                    ? p.getDescription().trim()
                    : (p.getShortDescription() != null && !p.getShortDescription().isBlank() ? p.getShortDescription().trim() : title);

            String link = p.getSlug() != null && !p.getSlug().isBlank()
                    ? frontendBaseUrl + "/product/" + p.getSlug().trim()
                    : frontendBaseUrl + "/products";

            String imageLink = resolveImageUrl(p.getProductimageUrl());
            String categoryName = p.getCategory() != null && p.getCategory().getName() != null
                    ? p.getCategory().getName().trim()
                    : "Apparel";

            BigDecimal regularPrice = p.getPrice() != null ? p.getPrice() : BigDecimal.ZERO;
            BigDecimal salePrice = p.getDiscountPrice();

            xml.append("    <item>\n");
            xml.append("      <g:id>").append(escapeXml(id)).append("</g:id>\n");
            xml.append("      <g:title><![CDATA[").append(sanitizeCdata(title)).append("]]></g:title>\n");
            xml.append("      <g:description><![CDATA[").append(sanitizeCdata(description)).append("]]></g:description>\n");
            xml.append("      <g:link>").append(escapeXml(link)).append("</g:link>\n");
            xml.append("      <g:image_link>").append(escapeXml(imageLink)).append("</g:image_link>\n");
            xml.append("      <g:brand>StyleNest Fashion</g:brand>\n");
            xml.append("      <g:condition>new</g:condition>\n");
            xml.append("      <g:availability>in stock</g:availability>\n");
            xml.append("      <g:price>").append(formatPrice(regularPrice)).append(" INR</g:price>\n");

            if (salePrice != null && salePrice.compareTo(BigDecimal.ZERO) > 0 && salePrice.compareTo(regularPrice) < 0) {
                xml.append("      <g:sale_price>").append(formatPrice(salePrice)).append(" INR</g:sale_price>\n");
            }

            xml.append("      <g:google_product_category>Apparel &amp; Accessories &gt; Clothing</g:google_product_category>\n");
            xml.append("      <g:product_type><![CDATA[").append(sanitizeCdata(categoryName)).append("]]></g:product_type>\n");

            if (p.getShippingWeightGrams() != null && p.getShippingWeightGrams().compareTo(BigDecimal.ZERO) > 0) {
                xml.append("      <g:shipping_weight>").append(p.getShippingWeightGrams().intValue()).append(" g</g:shipping_weight>\n");
            } else {
                xml.append("      <g:shipping_weight>350 g</g:shipping_weight>\n");
            }

            xml.append("    </item>\n");
        }

        xml.append("  </channel>\n");
        xml.append("</rss>\n");

        return xml.toString();
    }

    private String resolveImageUrl(String rawUrl) {
        if (rawUrl == null || rawUrl.isBlank()) {
            return frontendBaseUrl + "/assets/stylenest-logo.jpeg";
        }
        String trimmed = rawUrl.trim();
        if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            return trimmed;
        }
        if (trimmed.startsWith("/")) {
            return backendBaseUrl + trimmed;
        }
        return backendBaseUrl + "/" + trimmed;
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
