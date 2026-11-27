package com.taller.security.config;

import com.github.benmanes.caffeine.cache.Caffeine;
import java.time.Duration;
import java.util.List;
import org.springframework.cache.CacheManager;
import org.springframework.cache.caffeine.CaffeineCache;
import org.springframework.cache.support.SimpleCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Caches acotadas para catálogos de lectura frecuente. Nunca almacena sesiones,
 * usuarios ni respuestas personalizadas.
 */
@Configuration
public class CatalogCacheConfig {
    public static final String POSTAL_BY_CODE = "postalByCode";
    public static final String VEHICLE_MAKES = "vehicleMakes";
    public static final String VEHICLE_MODELS = "vehicleModels";
    public static final String VEHICLE_VERSIONS = "vehicleVersions";
    public static final String STATUS_CATALOG = "statusCatalog";

    @Bean
    public CacheManager cacheManager() {
        SimpleCacheManager manager = new SimpleCacheManager();
        manager.setCaches(List.of(
                cache(POSTAL_BY_CODE, 2_000, Duration.ofHours(6)),
                cache(VEHICLE_MAKES, 200, Duration.ofHours(1)),
                cache(VEHICLE_MODELS, 500, Duration.ofHours(1)),
                cache(VEHICLE_VERSIONS, 1_000, Duration.ofHours(1)),
                cache(STATUS_CATALOG, 20, Duration.ofMinutes(10))
        ));
        return manager;
    }

    private CaffeineCache cache(String name, long maximumSize, Duration ttl) {
        return new CaffeineCache(name, Caffeine.newBuilder()
                .maximumSize(maximumSize)
                .expireAfterWrite(ttl)
                .build());
    }
}
