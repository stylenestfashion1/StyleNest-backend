package com.stylenest.stylenest_backend.service;

public interface ProductFeedService {

    /**
     * Generates an RSS 2.0 / Google Merchant compliant XML product catalog feed
     * for Meta (Facebook & Instagram Shopping) and Google Shopping.
     */
    String generateMetaCatalogXml();
}
