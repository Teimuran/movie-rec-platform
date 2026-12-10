package com.movierec.platform.catalog.seed;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.catalog")
public record CatalogSeedProperties(boolean seedEnabled, boolean refreshOnStartup) {
}
