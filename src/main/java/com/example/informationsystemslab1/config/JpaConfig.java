package com.example.informationsystemslab1.config;

import com.example.informationsystemslab1.cache.LabWorkIdentityMap;
import com.example.informationsystemslab1.cache.statistics.LabWorkCacheStatistics;
import com.example.informationsystemslab1.entity.LabWork;
import org.ehcache.CacheManager;
import org.ehcache.config.builders.CacheConfigurationBuilder;
import org.ehcache.config.builders.CacheManagerBuilder;
import org.ehcache.config.builders.ExpiryPolicyBuilder;
import org.ehcache.config.builders.ResourcePoolsBuilder;
import org.eclipse.persistence.config.PersistenceUnitProperties;
import org.eclipse.persistence.sessions.SessionCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.orm.jpa.JpaVendorAdapter;
import org.springframework.orm.jpa.vendor.EclipseLinkJpaVendorAdapter;

import java.util.Map;
import java.util.Optional;

@Configuration
public class JpaConfig {

    @Bean(destroyMethod = "close")
    public CacheManager labWorkCacheManager() {
        return CacheManagerBuilder.newCacheManagerBuilder()
                .withCache(LabWorkIdentityMap.CACHE_NAME,
                        CacheConfigurationBuilder.newCacheConfigurationBuilder(
                                        Object.class, LabWork.class, ResourcePoolsBuilder.heap(256))
                                .withExpiry(ExpiryPolicyBuilder.noExpiration()))
                .build(true);
    }

    @Bean
    public JpaVendorAdapter jpaVendorAdapter(CacheManager labWorkCacheManager,
                                             Optional<LabWorkCacheStatistics> cacheStatistics) {
        SessionCustomizer cacheCustomizer = session -> {
            LabWorkIdentityMap.configure(session, labWorkCacheManager);
            cacheStatistics.ifPresent(session::setProfiler);
        };
        EclipseLinkJpaVendorAdapter adapter = new EclipseLinkJpaVendorAdapter() {
            @Override
            public Map<String, Object> getJpaPropertyMap() {
                Map<String, Object> properties = super.getJpaPropertyMap();
                properties.put(PersistenceUnitProperties.SESSION_CUSTOMIZER, cacheCustomizer);
                return properties;
            }
        };

        // для локального тестирования
        adapter.setGenerateDdl(true);

        return adapter;
    }
}
