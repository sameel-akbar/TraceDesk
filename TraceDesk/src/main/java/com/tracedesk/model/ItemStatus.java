package com.tracedesk.model;

public enum ItemStatus {
    OPEN,
    CLAIMED;

    @Override
    public String toString() {
        return name().charAt(0) + name().substring(1).toLowerCase();
    }
}
