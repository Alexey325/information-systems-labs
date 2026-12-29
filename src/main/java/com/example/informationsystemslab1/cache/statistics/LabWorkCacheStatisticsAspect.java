package com.example.informationsystemslab1.cache.statistics;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Aspect
@Component
@ConditionalOnProperty(name = "app.cache.statistics.enabled", havingValue = "true")
public class LabWorkCacheStatisticsAspect {

    private static final Logger log = LoggerFactory.getLogger(LabWorkCacheStatisticsAspect.class);

    private final LabWorkCacheStatistics statistics;

    public LabWorkCacheStatisticsAspect(LabWorkCacheStatistics statistics) {
        this.statistics = statistics;
    }

    @Around(value = "bean(labWorkRepository) && execution(* findById(..)) && args(id)",
            argNames = "joinPoint,id")
    public Object logCacheStatistics(ProceedingJoinPoint joinPoint, Long id) throws Throwable {
        LabWorkCacheLookup lookup = statistics.begin(id);
        try {
            return joinPoint.proceed();
        } finally {
            statistics.end();
            log.info("LabWork.findById id={} l2Hits={} l2Misses={}", id, lookup.hits(), lookup.misses());
        }
    }
}
