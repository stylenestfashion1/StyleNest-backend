package com.stylenest.stylenest_backend.service;

import com.stylenest.stylenest_backend.dto.marketing.MarketingPixelAdminResponse;
import com.stylenest.stylenest_backend.dto.marketing.MarketingPixelPublicResponse;
import com.stylenest.stylenest_backend.dto.marketing.MarketingPixelUpdateRequest;

public interface MarketingPixelService {

    MarketingPixelAdminResponse getAdminConfig();

    MarketingPixelPublicResponse getPublicConfig();

    MarketingPixelAdminResponse updateConfig(MarketingPixelUpdateRequest request);

    String getEffectiveCapiToken();

    String getEffectivePixelId();
}
