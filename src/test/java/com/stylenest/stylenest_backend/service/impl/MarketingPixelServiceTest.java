package com.stylenest.stylenest_backend.service.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.stylenest.stylenest_backend.dto.marketing.MarketingPixelAdminResponse;
import com.stylenest.stylenest_backend.dto.marketing.MarketingPixelPublicResponse;
import com.stylenest.stylenest_backend.dto.marketing.MarketingPixelUpdateRequest;
import com.stylenest.stylenest_backend.entity.MarketingPixelConfig;
import com.stylenest.stylenest_backend.repository.MarketingPixelConfigRepository;

@ExtendWith(MockitoExtension.class)
class MarketingPixelServiceTest {

    @Mock
    private MarketingPixelConfigRepository repository;

    @InjectMocks
    private MarketingPixelServiceImpl marketingPixelService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(marketingPixelService, "fallbackPixelId", "1104430832556005");
        ReflectionTestUtils.setField(marketingPixelService, "fallbackCapiToken", "FALLBACK_TOKEN_123");
    }

    @Test
    @DisplayName("Should initialize default singleton if not yet created")
    void testGetAdminConfig_LazyCreation() {
        when(repository.findById(MarketingPixelConfig.SINGLETON_ID)).thenReturn(Optional.empty());
        when(repository.save(any(MarketingPixelConfig.class))).thenAnswer(invocation -> invocation.getArgument(0));

        MarketingPixelAdminResponse response = marketingPixelService.getAdminConfig();

        assertNotNull(response);
        assertEquals("1104430832556005", response.getMetaPixelId());
        assertEquals("G-CTCTRH79QC", response.getGoogleAnalyticsId());
        assertFalse(response.isMetaCapiConfigured());
        assertFalse(response.isClarityConfigured());
        assertEquals("https://api.stylenestfashion.com/api/feeds/meta-catalog.xml", response.getCatalogFeedUrl());
        verify(repository, times(1)).save(any(MarketingPixelConfig.class));
    }

    @Test
    @DisplayName("Should update marketing pixel config and report configured flags")
    void testUpdateConfig_Success() {
        MarketingPixelConfig existing = MarketingPixelConfig.builder()
                .id(MarketingPixelConfig.SINGLETON_ID)
                .metaPixelId("1104430832556005")
                .metaCapiToken("")
                .googleAnalyticsId("G-CTCTRH79QC")
                .catalogFeedUrl("https://api.stylenestfashion.com/api/feeds/meta-catalog.xml")
                .build();

        when(repository.findById(MarketingPixelConfig.SINGLETON_ID)).thenReturn(Optional.of(existing));
        when(repository.save(any(MarketingPixelConfig.class))).thenAnswer(invocation -> invocation.getArgument(0));

        MarketingPixelUpdateRequest request = MarketingPixelUpdateRequest.builder()
                .metaCapiToken("EAAX_TEST_TOKEN_XYZ")
                .clarityProjectId("cl_test_project_999")
                .googleTagManagerId("GTM-TEST123")
                .build();

        MarketingPixelAdminResponse response = marketingPixelService.updateConfig(request);

        assertNotNull(response);
        assertEquals("EAAX_TEST_TOKEN_XYZ", response.getMetaCapiToken());
        assertTrue(response.isMetaCapiConfigured());
        assertEquals("cl_test_project_999", response.getClarityProjectId());
        assertTrue(response.isClarityConfigured());
        assertEquals("GTM-TEST123", response.getGoogleTagManagerId());
        assertTrue(response.isGtmConfigured());
    }

    @Test
    @DisplayName("Should return public response without exposing CAPI token")
    void testGetPublicConfig_SafeExposure() {
        MarketingPixelConfig config = MarketingPixelConfig.builder()
                .id(MarketingPixelConfig.SINGLETON_ID)
                .metaPixelId("1104430832556005")
                .metaCapiToken("SUPER_SECRET_CAPI_TOKEN")
                .googleAnalyticsId("G-CTCTRH79QC")
                .clarityProjectId("cl_public_id")
                .googleTagManagerId("GTM-ABCDEF")
                .build();

        when(repository.findById(MarketingPixelConfig.SINGLETON_ID)).thenReturn(Optional.of(config));

        MarketingPixelPublicResponse response = marketingPixelService.getPublicConfig();

        assertNotNull(response);
        assertEquals("1104430832556005", response.getMetaPixelId());
        assertEquals("G-CTCTRH79QC", response.getGoogleAnalyticsId());
        assertEquals("cl_public_id", response.getClarityProjectId());
        assertEquals("GTM-ABCDEF", response.getGoogleTagManagerId());
    }

    @Test
    @DisplayName("Should return effective CAPI token from DB if present, otherwise fallback")
    void testGetEffectiveCapiToken() {
        // 1. With DB token
        MarketingPixelConfig withToken = MarketingPixelConfig.builder()
                .id(MarketingPixelConfig.SINGLETON_ID)
                .metaCapiToken("DB_ACTIVE_TOKEN")
                .build();
        when(repository.findById(MarketingPixelConfig.SINGLETON_ID)).thenReturn(Optional.of(withToken));
        assertEquals("DB_ACTIVE_TOKEN", marketingPixelService.getEffectiveCapiToken());

        // 2. Without DB token
        MarketingPixelConfig emptyToken = MarketingPixelConfig.builder()
                .id(MarketingPixelConfig.SINGLETON_ID)
                .metaCapiToken("")
                .build();
        when(repository.findById(MarketingPixelConfig.SINGLETON_ID)).thenReturn(Optional.of(emptyToken));
        assertEquals("FALLBACK_TOKEN_123", marketingPixelService.getEffectiveCapiToken());
    }
}
