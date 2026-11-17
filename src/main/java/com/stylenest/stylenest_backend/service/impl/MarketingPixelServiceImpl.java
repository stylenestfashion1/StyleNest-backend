package com.stylenest.stylenest_backend.service.impl;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.stylenest.stylenest_backend.dto.marketing.MarketingPixelAdminResponse;
import com.stylenest.stylenest_backend.dto.marketing.MarketingPixelPublicResponse;
import com.stylenest.stylenest_backend.dto.marketing.MarketingPixelUpdateRequest;
import com.stylenest.stylenest_backend.entity.MarketingPixelConfig;
import com.stylenest.stylenest_backend.repository.MarketingPixelConfigRepository;
import com.stylenest.stylenest_backend.service.MarketingPixelService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional
public class MarketingPixelServiceImpl implements MarketingPixelService {

    private static final String DEFAULT_META_PIXEL_ID = "2220264888551482";
    private static final String DEFAULT_GA4_ID = "G-CTCTRH79QC";
    private static final String DEFAULT_CATALOG_FEED_URL = "https://api.stylenestfashion.com/api/feeds/meta-catalog.xml";

    private final MarketingPixelConfigRepository repository;

    @Value("${meta.pixel.id:2220264888551482}")
    private String fallbackPixelId;

    @Value("${meta.capi.access-token:}")
    private String fallbackCapiToken;

    @Override
    @Transactional(readOnly = true)
    public MarketingPixelAdminResponse getAdminConfig() {
        MarketingPixelConfig config = getOrCreateSingleton();
        return toAdminResponse(config);
    }

    @Override
    @Transactional(readOnly = true)
    public MarketingPixelPublicResponse getPublicConfig() {
        MarketingPixelConfig config = getOrCreateSingleton();
        return MarketingPixelPublicResponse.builder()
                .metaPixelId(config.getMetaPixelId())
                .googleAnalyticsId(config.getGoogleAnalyticsId())
                .clarityProjectId(config.getClarityProjectId())
                .googleTagManagerId(config.getGoogleTagManagerId())
                .googleAdsId(config.getGoogleAdsId())
                .build();
    }

    @Override
    public MarketingPixelAdminResponse updateConfig(MarketingPixelUpdateRequest request) {
        MarketingPixelConfig config = getOrCreateSingleton();

        if (request.getMetaPixelId() != null && !request.getMetaPixelId().isBlank()) {
            config.setMetaPixelId(request.getMetaPixelId().trim());
        }
        if (request.getMetaCapiToken() != null) {
            config.setMetaCapiToken(request.getMetaCapiToken().trim());
        }
        if (request.getGoogleAnalyticsId() != null) {
            config.setGoogleAnalyticsId(request.getGoogleAnalyticsId().trim());
        }
        if (request.getClarityProjectId() != null) {
            config.setClarityProjectId(request.getClarityProjectId().trim());
        }
        if (request.getGoogleTagManagerId() != null) {
            config.setGoogleTagManagerId(request.getGoogleTagManagerId().trim());
        }
        if (request.getGoogleAdsId() != null) {
            config.setGoogleAdsId(request.getGoogleAdsId().trim());
        }

        MarketingPixelConfig saved = repository.save(config);
        return toAdminResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public String getEffectiveCapiToken() {
        MarketingPixelConfig config = repository.findById(MarketingPixelConfig.SINGLETON_ID).orElse(null);
        if (config != null && config.getMetaCapiToken() != null && !config.getMetaCapiToken().isBlank()) {
            return config.getMetaCapiToken().trim();
        }
        return fallbackCapiToken != null ? fallbackCapiToken.trim() : "";
    }

    @Override
    @Transactional(readOnly = true)
    public String getEffectivePixelId() {
        MarketingPixelConfig config = repository.findById(MarketingPixelConfig.SINGLETON_ID).orElse(null);
        if (config != null && config.getMetaPixelId() != null && !config.getMetaPixelId().isBlank()) {
            return config.getMetaPixelId().trim();
        }
        return fallbackPixelId != null ? fallbackPixelId.trim() : DEFAULT_META_PIXEL_ID;
    }

    private MarketingPixelConfig getOrCreateSingleton() {
        return repository.findById(MarketingPixelConfig.SINGLETON_ID).orElseGet(() -> {
            MarketingPixelConfig initial = MarketingPixelConfig.builder()
                    .id(MarketingPixelConfig.SINGLETON_ID)
                    .metaPixelId(DEFAULT_META_PIXEL_ID)
                    .metaCapiToken("")
                    .googleAnalyticsId(DEFAULT_GA4_ID)
                    .clarityProjectId("")
                    .googleTagManagerId("")
                    .googleAdsId("")
                    .catalogFeedUrl(DEFAULT_CATALOG_FEED_URL)
                    .build();
            return repository.save(initial);
        });
    }

    private MarketingPixelAdminResponse toAdminResponse(MarketingPixelConfig config) {
        boolean hasCapi = config.getMetaCapiToken() != null && !config.getMetaCapiToken().isBlank()
                && !"ACCESS_TOKEN".equalsIgnoreCase(config.getMetaCapiToken());
        boolean hasClarity = config.getClarityProjectId() != null && !config.getClarityProjectId().isBlank();
        boolean hasGtm = config.getGoogleTagManagerId() != null && !config.getGoogleTagManagerId().isBlank();

        return MarketingPixelAdminResponse.builder()
                .metaPixelId(config.getMetaPixelId())
                .metaCapiToken(config.getMetaCapiToken())
                .metaCapiConfigured(hasCapi)
                .googleAnalyticsId(config.getGoogleAnalyticsId())
                .clarityProjectId(config.getClarityProjectId())
                .clarityConfigured(hasClarity)
                .googleTagManagerId(config.getGoogleTagManagerId())
                .gtmConfigured(hasGtm)
                .googleAdsId(config.getGoogleAdsId())
                .catalogFeedUrl(config.getCatalogFeedUrl() != null ? config.getCatalogFeedUrl() : DEFAULT_CATALOG_FEED_URL)
                .updatedAt(config.getUpdatedAt())
                .build();
    }
}
