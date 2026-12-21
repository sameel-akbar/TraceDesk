package com.tracedesk.model;

public enum ItemType {
    LOST,
    FOUND;

    @Override
    public String toString() {
        return name().charAt(0) + name().substring(1).toLowerCase();
    }
}
