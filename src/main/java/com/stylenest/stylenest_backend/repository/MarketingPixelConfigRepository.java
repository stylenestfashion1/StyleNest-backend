package com.stylenest.stylenest_backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.stylenest.stylenest_backend.entity.MarketingPixelConfig;

@Repository
public interface MarketingPixelConfigRepository extends JpaRepository<MarketingPixelConfig, Long> {
}
