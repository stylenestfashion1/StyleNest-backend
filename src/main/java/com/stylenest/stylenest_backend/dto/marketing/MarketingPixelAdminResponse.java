package com.stylenest.stylenest_backend.dto.marketing;

import java.time.LocalDateTime;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MarketingPixelAdminResponse {
    private String metaPixelId;
    private String metaCapiToken;
    private boolean metaCapiConfigured;
    private String googleAnalyticsId;
    private String clarityProjectId;
    private boolean clarityConfigured;
    private String googleTagManagerId;
    private boolean gtmConfigured;
    private String googleAdsId;
    private String catalogFeedUrl;
    private LocalDateTime updatedAt;
}
