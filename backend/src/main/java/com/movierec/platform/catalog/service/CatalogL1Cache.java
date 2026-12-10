package com.movierec.platform.catalog.service;

import lombok.RequiredArgsConstructor;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Small typed facade over the configured Caffeine cache manager. All catalog
 * DTOs are immutable, so values can be shared safely between requests.
 */
@Component
@RequiredArgsConstructor
public class CatalogL1Cache {

    private final CacheManager cacheManager;

    @SuppressWarnings("unchecked")
    public <T> Optional<T> get(String cacheName, Object key) {
        Cache cache = cacheManager.getCache(cacheName);
        if (cache == null) {
            return Optional.empty();
        }
        Cache.ValueWrapper wrapper = cache.get(key);
        return wrapper == null ? Optional.empty() : Optional.of((T) wrapper.get());
    }

    public void put(String cacheName, Object key, Object value) {
        Cache cache = cacheManager.getCache(cacheName);
        if (cache != null && value != null) {
            cache.put(key, value);
        }
    }

    public void evict(String cacheName, Object key) {
        Cache cache = cacheManager.getCache(cacheName);
        if (cache != null) {
            cache.evict(key);
        }
    }

    /**
     * Clears every configured L1 cache after a batch catalog refresh.
     */
    public void clearAll() {
        for (String cacheName : cacheManager.getCacheNames()) {
            Cache cache = cacheManager.getCache(cacheName);
            if (cache != null) {
                cache.clear();
            }
        }
    }
}
