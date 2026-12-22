package com.foundercrm.ai;

import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

public final class SignalDetector {
    private static final Pattern QUOTED_REPLY = Pattern.compile(
            "(?im)^\\h*(?:>|on .+ wrote:|--+\\h*original message\\h*--+|from: )");
    private static final Pattern NEGATION = Pattern.compile(
            "\\b(no|not|never|without|needn't|[a-z]+n't|cancelled|canceled|unnecessary|declined|postponed)\\b");
    private static final Pattern CONFIRMED = Pattern.compile(
            "\\b(?:(?:meeting|demo|call) (?:is |has been )?(?:confirmed|booked|scheduled)"
            + "|(?:confirmed|booked|scheduled) (?:our |the |a )?(?:meeting|demo|call))\\b");
    private static final Pattern PRICING = Pattern.compile(
            "\\b(pricing|proposal|quote)\\b");

    private SignalDetector() {}

    public record StageSignal(String stageName, String label) {}

    static String currentText(String body) {
        return body == null ? "" : QUOTED_REPLY.split(body, 2)[0].strip();
    }

    private static String normalize(String text) {
        return currentText(text).toLowerCase(Locale.ROOT).replace('’', '\'').replaceAll("\\s+", " ");
    }

    public static boolean requestsMeeting(String text) {
        String body = normalize(text);
        return !NEGATION.matcher(body).find() && containsAny(body, "schedule a demo", "schedule a call",
                "book a time", "let's meet", "can we meet", "grab time", "set up a demo", "schedule a meeting");
    }

    public static Optional<StageSignal> detect(String text) {
        String body = normalize(text);
        // A negative mention is not evidence of a positive milestone. Only explicit
        // rejection phrases can produce a loss and a question cannot close a deal.
        if (!body.contains("?") && containsAny(body, "not a fit", "we're going with someone else",
                "we chose another", "we're not moving forward", "we are not moving forward",
                "decided not to move forward", "decided not to proceed")) {
            return Optional.of(new StageSignal("Closed Lost", "a reason to pass"));
        }
        if (NEGATION.matcher(body).find()) return Optional.empty();
        if (containsAny(body, "redline", "legal review", "procurement", "master service", "data processing")) {
            return Optional.of(new StageSignal("Negotiation", "a contracting signal"));
        }
        if (PRICING.matcher(body).find()) {
            return Optional.of(new StageSignal("Proposal", "a pricing request"));
        }
        if (!body.contains("?") && CONFIRMED.matcher(body).find()
                && !containsAny(body, "if ", "once ", "when ", "will be ", "may be ", "might be ")) {
            return Optional.of(new StageSignal("Meeting Scheduled", "a meeting confirmation"));
        }
        if (containsAny(body, "we're interested", "we are interested", "evaluating", "sounds useful")) {
            return Optional.of(new StageSignal("Qualified", "an interest signal"));
        }
        return Optional.empty();
    }

    private static boolean containsAny(String text, String... needles) {
        for (String needle : needles) {
            if (text.contains(needle)) return true;
        }
        return false;
    }
}
