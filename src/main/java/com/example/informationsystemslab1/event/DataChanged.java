package com.example.informationsystemslab1.event;

import java.util.List;

public record DataChanged(List<Resource> resources) {
    public DataChanged(Resource... resources) {
        this(List.of(resources));
    }

    public enum Resource {
        LAB_WORKS,
        DISCIPLINES,
        PEOPLE,
        LOCATIONS
    }
}
