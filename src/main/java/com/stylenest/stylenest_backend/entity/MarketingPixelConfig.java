package com.stylenest.stylenest_backend.entity;

import java.time.LocalDateTime;

import org.hibernate.annotations.UpdateTimestamp;

import jakarta.persistence.*;
import lombok.*;

/**
 * Singleton configuration for tracking pixels, tags, and catalog feeds.
 * Always exactly one row (id = SINGLETON_ID), same pattern as RentalSettings.
 * Managed via Admin Console -> Marketing & Pixels.
 */
@Entity
@Table(name = "marketing_pixel_config")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MarketingPixelConfig {

    public static final long SINGLETON_ID = 1L;

    @Id
    private Long id;

    /** Meta / Facebook Pixel ID (storefront client-side). */
    @Column(nullable = false, length = 100)
    private String metaPixelId;

    /** Meta Conversions API (CAPI) System User Access Token (backend server-side). */
    @Column(length = 1000)
    private String metaCapiToken;

    /** Google Analytics 4 Measurement ID (e.g., G-CTCTRH79QC). */
    @Column(length = 100)
    private String googleAnalyticsId;

    /** Microsoft Clarity Project ID for heatmaps & session recordings. */
    @Column(length = 100)
    private String clarityProjectId;

    /** Google Tag Manager Container ID (e.g., GTM-XXXXXXX). */
    @Column(length = 100)
    private String googleTagManagerId;

    /** Google Ads Conversion Tracking ID (e.g., AW-XXXXXXXXX). */
    @Column(length = 100)
    private String googleAdsId;

    /** Public URL for automated Meta / Google Merchant catalog sync. */
    @Column(length = 500)
    private String catalogFeedUrl;

    @UpdateTimestamp
    private LocalDateTime updatedAt;
}
