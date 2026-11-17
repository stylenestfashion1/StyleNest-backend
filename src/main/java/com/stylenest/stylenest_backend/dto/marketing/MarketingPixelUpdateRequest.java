package com.stylenest.stylenest_backend.dto.marketing;

import jakarta.validation.constraints.Size;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MarketingPixelUpdateRequest {

    @Size(max = 100, message = "Meta Pixel ID must not exceed 100 characters")
    private String metaPixelId;

    @Size(max = 1000, message = "Meta CAPI token must not exceed 1000 characters")
    private String metaCapiToken;

    @Size(max = 100, message = "Google Analytics ID must not exceed 100 characters")
    private String googleAnalyticsId;

    @Size(max = 100, message = "Clarity Project ID must not exceed 100 characters")
    private String clarityProjectId;

    @Size(max = 100, message = "Google Tag Manager ID must not exceed 100 characters")
    private String googleTagManagerId;

    @Size(max = 100, message = "Google Ads ID must not exceed 100 characters")
    private String googleAdsId;
}
