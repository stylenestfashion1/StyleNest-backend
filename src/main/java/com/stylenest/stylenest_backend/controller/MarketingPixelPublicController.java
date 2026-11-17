package com.stylenest.stylenest_backend.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.stylenest.stylenest_backend.dto.marketing.MarketingPixelPublicResponse;
import com.stylenest.stylenest_backend.response.ApiResponse;
import com.stylenest.stylenest_backend.service.MarketingPixelService;

import lombok.RequiredArgsConstructor;

/**
 * Public endpoint to fetch configured tracking IDs (Meta Pixel, Clarity, GTM, GA4).
 * Exposed to storefront for client-side tag initialisation. Never includes secret tokens.
 */
@RestController
@RequestMapping("/api/marketing/pixels")
@RequiredArgsConstructor
public class MarketingPixelPublicController {

    private final MarketingPixelService marketingPixelService;

    @GetMapping
    public ResponseEntity<ApiResponse<MarketingPixelPublicResponse>> getPublicPixels() {
        return ResponseEntity.ok(
                ApiResponse.success("Marketing pixels fetched", marketingPixelService.getPublicConfig()));
    }
}
