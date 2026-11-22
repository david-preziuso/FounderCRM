package com.foundercrm.ai;

import java.util.Locale;
import java.util.Optional;

public final class SignalDetector {

    private SignalDetector() {
    }

    public record StageSignal(String stageName, String label) {
    }

    public static Optional<StageSignal> detect(String text) {
        if (text == null || text.isBlank()) {
            return Optional.empty();
        }
        String normalized = text.toLowerCase(Locale.ROOT);
        if (containsAny(normalized, "not a fit", "going with someone else", "chose another", "not moving forward", "decided not to")) {
            return Optional.of(new StageSignal("Closed Lost", "a reason to pass"));
        }
        if (containsAny(normalized, "redline", "legal review", "procurement", "master service", "data processing")) {
            return Optional.of(new StageSignal("Negotiation", "a contracting signal"));
        }
        if (containsAny(normalized, "send pricing", "pricing", "proposal", "quote", "send a quote")) {
            return Optional.of(new StageSignal("Proposal", "a pricing request"));
        }
        if (containsAny(normalized, "schedule a demo", "schedule a call", "book a time", "let's meet", "can we meet", "grab time", "set up a demo")) {
            return Optional.of(new StageSignal("Meeting Scheduled", "a meeting request"));
        }
        if (containsAny(normalized, "we're interested", "we are interested", "evaluating", "sounds useful")) {
            return Optional.of(new StageSignal("Qualified", "an interest signal"));
        }
        return Optional.empty();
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
