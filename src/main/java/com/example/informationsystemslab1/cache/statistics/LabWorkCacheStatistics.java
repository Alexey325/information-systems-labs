package com.example.informationsystemslab1.cache.statistics;

import com.example.informationsystemslab1.entity.LabWork;
import org.eclipse.persistence.internal.sessions.AbstractSession;
import org.eclipse.persistence.queries.DatabaseQuery;
import org.eclipse.persistence.queries.ReadObjectQuery;
import org.eclipse.persistence.sessions.SessionProfilerAdapter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.Objects;

@Component
@ConditionalOnProperty(name = "app.cache.statistics.enabled", havingValue = "true")
public final class LabWorkCacheStatistics extends SessionProfilerAdapter {

    private final ThreadLocal<LabWorkCacheLookup> currentLookup = new ThreadLocal<>();

    LabWorkCacheLookup begin(Long id) {
        LabWorkCacheLookup lookup = new LabWorkCacheLookup(id);
        currentLookup.set(lookup);
        return lookup;
    }

    void end() {
        currentLookup.remove();
    }

    @Override
    public int getProfileWeight() {
        return NORMAL;
    }

    @Override
    public void occurred(String operation, DatabaseQuery query, AbstractSession session) {
        LabWorkCacheLookup lookup = currentLookup.get();
        if (lookup == null || session.isUnitOfWork()) {
            return;
        }

        if (!(query instanceof ReadObjectQuery readQuery)) {
            return;
        }

        boolean matchesLookup = readQuery.getReferenceClass() == LabWork.class
                && Objects.equals(lookup.id(), readQuery.getSelectionId());
        if (!matchesLookup) {
            return;
        }

        if (CacheHits.equals(operation)) {
            lookup.recordHit();
        } else if (CacheMisses.equals(operation)) {
            lookup.recordMiss();
        }
    }
}
