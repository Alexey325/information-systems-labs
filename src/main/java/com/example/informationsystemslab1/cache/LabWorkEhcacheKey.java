package com.example.informationsystemslab1.cache;

import com.example.informationsystemslab1.entity.LabWork;
import org.ehcache.Cache;
import org.eclipse.persistence.internal.identitymaps.WeakCacheKey;

final class LabWorkEhcacheKey extends WeakCacheKey {

    private final Object entryKey = new Object();
    private final Cache<Object, LabWork> cache;

    LabWorkEhcacheKey(Object id, Object value, Object writeLockValue, long readTime,
                      Cache<Object, LabWork> cache) {
        super(id, null, writeLockValue, readTime, false);
        this.cache = cache;
        setObject(value);
    }

    @Override
    public Object getObject() {
        LabWork cached = cache.get(entryKey);
        if (cached != null) {
            return cached;
        }
        boolean holdsKeyLock = getActiveThread() == Thread.currentThread();
        if (holdsKeyLock || getOwningMap() == null) {
            return super.getObject();
        }
        return null;
    }

    @Override
    public void setObject(Object value) {
        super.setObject(value);
        if (value == null) {
            discard();
        } else {
            cache.put(entryKey, (LabWork) value);
        }
    }

    @Override
    public void setInvalidationState(int state) {
        super.setInvalidationState(state);
        if (state == CACHE_KEY_INVALID) {
            discard();
        }
    }

    @Override
    public void updateAccess() {
        // Восстанавливаем запись Ehcache после обновления объекта
        if (getActiveThread() == Thread.currentThread() && getInvalidationState() != CACHE_KEY_INVALID) {
            LabWork current = (LabWork) super.getObject();
            if (current != null) {
                cache.putIfAbsent(entryKey, current);
            }
        }
    }

    void discard() {
        cache.remove(entryKey);
    }
}
