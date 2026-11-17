package com.stylenest.stylenest_backend.controller.admin;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.stylenest.stylenest_backend.dto.marketing.MarketingPixelAdminResponse;
import com.stylenest.stylenest_backend.dto.marketing.MarketingPixelUpdateRequest;
import com.stylenest.stylenest_backend.response.ApiResponse;
import com.stylenest.stylenest_backend.service.MarketingPixelService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/**
 * Admin management endpoints for marketing pixels, tags, feeds, and tokens.
 * Covered by the existing /api/admin/** hasRole("ADMIN") rule in SecurityConfig.
 */
@RestController
@RequestMapping("/api/admin/marketing/pixels")
@RequiredArgsConstructor
public class AdminMarketingPixelController {

    private final MarketingPixelService marketingPixelService;

    @GetMapping
    public ResponseEntity<ApiResponse<MarketingPixelAdminResponse>> getMarketingPixels() {
        return ResponseEntity.ok(
                ApiResponse.success("Marketing pixel configuration fetched", marketingPixelService.getAdminConfig()));
    }

    @PutMapping
    public ResponseEntity<ApiResponse<MarketingPixelAdminResponse>> updateMarketingPixels(
            @Valid @RequestBody MarketingPixelUpdateRequest request) {
        return ResponseEntity.ok(
                ApiResponse.success("Marketing pixel configuration updated", marketingPixelService.updateConfig(request)));
    }
}
