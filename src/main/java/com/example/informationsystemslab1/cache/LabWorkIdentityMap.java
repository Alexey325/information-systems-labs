package com.example.informationsystemslab1.cache;

import com.example.informationsystemslab1.entity.LabWork;
import org.ehcache.Cache;
import org.ehcache.CacheManager;
import org.eclipse.persistence.descriptors.ClassDescriptor;
import org.eclipse.persistence.internal.identitymaps.CacheKey;
import org.eclipse.persistence.internal.identitymaps.WeakIdentityMap;
import org.eclipse.persistence.internal.sessions.AbstractSession;
import org.eclipse.persistence.sessions.Session;

// Сохраняет ключи и блокировки EclipseLink, хранит LabWork в Ehcache
public final class LabWorkIdentityMap extends WeakIdentityMap {

    public static final String CACHE_NAME = "lab-work-l2";
    private static final String CACHE_MANAGER_PROPERTY = LabWorkIdentityMap.class.getName();

    private final Cache<Object, LabWork> cache;

    public static void configure(Session session, CacheManager cacheManager) {
        session.setProperty(CACHE_MANAGER_PROPERTY, cacheManager);
        session.getClassDescriptor(LabWork.class).setIdentityMapClass(LabWorkIdentityMap.class);
    }

    public LabWorkIdentityMap(int size, ClassDescriptor descriptor, AbstractSession session, boolean isolated) {
        super(size, descriptor, session, isolated);
        cache = isolated ? null : ((CacheManager) session.getProperty(CACHE_MANAGER_PROPERTY))
                .getCache(CACHE_NAME, Object.class, LabWork.class);
    }

    @Override
    public CacheKey createCacheKey(Object id, Object value, Object writeLockValue, long readTime) {
        if (cache == null) {
            return super.createCacheKey(id, value, writeLockValue, readTime);
        }
        return new LabWorkEhcacheKey(id, value, writeLockValue, readTime, cache);
    }

    @Override
    protected CacheKey putCacheKeyIfAbsent(CacheKey key) {
        CacheKey existing = super.putCacheKeyIfAbsent(key);
        if (existing != null && key instanceof LabWorkEhcacheKey ehcacheKey) {
            ehcacheKey.discard();
        }
        return existing;
    }
}
