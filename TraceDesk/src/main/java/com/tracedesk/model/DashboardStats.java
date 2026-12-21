package com.tracedesk.model;

public record DashboardStats(long total, long lost, long found, long open, long claimed, long users) {
}
