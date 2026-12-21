package com.tracedesk.model;

public record MatchResult(Item item, int score, String explanation) implements Comparable<MatchResult> {
    @Override
    public int compareTo(MatchResult other) {
        return Integer.compare(other.score, score);
    }
}
