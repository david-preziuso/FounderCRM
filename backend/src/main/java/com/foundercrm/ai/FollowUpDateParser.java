package com.foundercrm.ai;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Locale;
import java.util.Optional;

public final class FollowUpDateParser {

    private FollowUpDateParser() {
    }

    public record Hint(Instant dueAt, boolean ambiguous, String phrase) {
    }

    public static Optional<Hint> parse(String text, Instant sentAt) {
        if (text == null || text.isBlank() || sentAt == null) {
            return Optional.empty();
        }
        String normalized = text.toLowerCase(Locale.ROOT);
        boolean commitment = containsAny(normalized, "reconnect", "follow up", "follow-up", "circle back", "check back", "ping me");
        boolean meetingAsk = containsAny(normalized, "demo", "meet", "call");
        boolean fuzzy = containsAny(normalized, "sometime", "early december", "soon", "later this month", "in a bit");
        boolean explicit = hasExplicitOffset(normalized);
        if ((commitment || meetingAsk) && fuzzy && !explicit) {
            return Optional.of(new Hint(null, true, "an unspecified time"));
        }
        if (!commitment) {
            return Optional.empty();
        }
        if (normalized.contains("in two weeks") || normalized.contains("in 2 weeks")) {
            return Optional.of(new Hint(sentAt.plus(14, ChronoUnit.DAYS), false, "in two weeks"));
        }
        if (normalized.contains("next week") || normalized.contains("in a week") || normalized.contains("in one week")) {
            return Optional.of(new Hint(sentAt.plus(7, ChronoUnit.DAYS), false, "next week"));
        }
        if (normalized.contains("in two days") || normalized.contains("in 2 days")) {
            return Optional.of(new Hint(sentAt.plus(2, ChronoUnit.DAYS), false, "in two days"));
        }
        if (normalized.contains("tomorrow")) {
            return Optional.of(new Hint(sentAt.plus(1, ChronoUnit.DAYS), false, "tomorrow"));
        }
        if (fuzzy) {
            return Optional.of(new Hint(null, true, "an unspecified time"));
        }
        return Optional.empty();
    }

    private static boolean hasExplicitOffset(String normalized) {
        return normalized.contains("in two weeks")
                || normalized.contains("in 2 weeks")
                || normalized.contains("next week")
                || normalized.contains("in a week")
                || normalized.contains("tomorrow")
                || normalized.contains("in two days")
                || normalized.contains("in 2 days");
    }

    private static boolean containsAny(String text, String... needles) {
        for (String needle : needles) {
            if (text.contains(needle)) {
                return true;
            }
        }
        return false;
    }
}
