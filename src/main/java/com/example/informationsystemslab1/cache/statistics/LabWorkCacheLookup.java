package com.example.informationsystemslab1.cache.statistics;

final class LabWorkCacheLookup {

    private final Long id;
    private int hits;
    private int misses;

    LabWorkCacheLookup(Long id) {
        this.id = id;
    }

    Long id() {
        return id;
    }

    void recordHit() {
        hits++;
    }

    void recordMiss() {
        misses++;
    }

    int hits() {
        return hits;
    }

    int misses() {
        return misses;
    }
}
