package com.tracedesk.model;

public record SearchCriteria(
        String keyword,
        ItemType type,
        String category,
        ItemStatus status,
        boolean myReportsOnly
) {
}
