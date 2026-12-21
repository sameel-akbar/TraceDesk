package com.tracedesk.service;

import com.tracedesk.model.Item;
import com.tracedesk.model.ItemStatus;
import com.tracedesk.model.MatchResult;

import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class MatchService {
    public List<MatchResult> findMatches(Item target, List<Item> candidates) {
        List<MatchResult> results = new ArrayList<>();
        for (Item candidate : candidates) {
            if (candidate.getId() == target.getId()
                    || candidate.getType() == target.getType()
                    || candidate.getStatus() != ItemStatus.OPEN) {
                continue;
            }
            MatchResult result = score(target, candidate);
            if (result.score() >= 5) {
                results.add(result);
            }
        }
        results.sort(null);
        return results;
    }

    public MatchResult score(Item first, Item second) {
        int score = 0;
        List<String> reasons = new ArrayList<>();

        if (equalsIgnoreCase(first.getCategory(), second.getCategory())) {
            score += 5;
            reasons.add("same category +5");
        }
        if (similarText(first.getLocation(), second.getLocation())) {
            score += 3;
            reasons.add("similar location +3");
        }
        int nameOverlap = overlap(first.getName(), second.getName());
        if (nameOverlap > 0) {
            int points = Math.min(4, nameOverlap * 2);
            score += points;
            reasons.add("name similarity +" + points);
        }
        int descriptionOverlap = overlap(first.getDescription(), second.getDescription());
        if (descriptionOverlap > 0) {
            int points = Math.min(3, descriptionOverlap);
            score += points;
            reasons.add("description similarity +" + points);
        }
        if (first.getEventDate() != null && second.getEventDate() != null) {
            long days = Math.abs(ChronoUnit.DAYS.between(first.getEventDate(), second.getEventDate()));
            if (days == 0) {
                score += 3;
                reasons.add("same date +3");
            } else if (days <= 2) {
                score += 2;
                reasons.add("near date +2");
            } else if (days <= 7) {
                score += 1;
                reasons.add("same week +1");
            }
        }
        return new MatchResult(second, score, String.join(", ", reasons));
    }

    private boolean similarText(String first, String second) {
        String a = normalize(first);
        String b = normalize(second);
        return !a.isBlank() && !b.isBlank() && (a.contains(b) || b.contains(a) || overlap(a, b) > 0);
    }

    private int overlap(String first, String second) {
        Set<String> a = tokens(first);
        Set<String> b = tokens(second);
        a.retainAll(b);
        return a.size();
    }

    private Set<String> tokens(String value) {
        Set<String> tokens = new HashSet<>();
        for (String token : normalize(value).split("\\s+")) {
            if (token.length() >= 3) {
                tokens.add(token);
            }
        }
        return tokens;
    }

    private String normalize(String value) {
        return value == null ? "" : value.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9 ]", " ")
                .replaceAll("\\s+", " ")
                .trim();
    }

    private boolean equalsIgnoreCase(String first, String second) {
        return first != null && second != null && first.equalsIgnoreCase(second);
    }
}
