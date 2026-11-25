package com.stylenest.stylenest_backend.controller;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.stylenest.stylenest_backend.service.ProductFeedService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@RestController
@RequestMapping("/api/feeds")
@CrossOrigin(origins = "*")
@RequiredArgsConstructor
@Slf4j
public class ProductFeedController {

    private final ProductFeedService productFeedService;

    @GetMapping(
            value = {
                    "/meta-catalog.xml",
                    "/meta-catalog.xml/",
                    "/google-catalog.xml",
                    "/google-catalog.xml/",
                    "/google-merchant.xml",
                    "/google-merchant.xml/",
                    "/google-feed.xml",
                    "/facebook-catalog.xml",
                    "/facebook-catalog.xml/",
                    "/catalog.xml",
                    "/catalog.xml/",
                    "/meta-catalog",
                    "/google-catalog",
                    "/catalog"
            },
            produces = MediaType.APPLICATION_XML_VALUE
    )
    public ResponseEntity<String> getMetaProductCatalog() {
        log.info("Request received for Meta/Google XML product catalog feed");
        String xml = productFeedService.generateMetaCatalogXml();

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_TYPE, "application/xml; charset=UTF-8")
                .header(HttpHeaders.CACHE_CONTROL, "public, max-age=3600")
                .body(xml);
    }
}
