package com.stylenest.stylenest_backend.dto.marketing;

import lombok.*;

/**
 * Publicly exposed tracking identifiers for client-side bootstrapping.
 * Never includes backend access tokens (e.g., CAPI token).
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MarketingPixelPublicResponse {
    private String metaPixelId;
    private String googleAnalyticsId;
    private String clarityProjectId;
    private String googleTagManagerId;
    private String googleAdsId;
}
