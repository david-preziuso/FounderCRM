package com.foundercrm.ai;

import com.foundercrm.domain.ClosedState;
import com.foundercrm.opportunity.OpportunityEntity;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

final class DealMatcher {
    private DealMatcher() {}

    static Optional<OpportunityEntity> match(List<OpportunityEntity> candidates, String subject, String body) {
        var open = candidates.stream()
                .filter(deal -> deal.getStage().getClosedState() == ClosedState.OPEN).toList();
        if (open.size() <= 1) return open.stream().findFirst();

        // Never break ties by value. Require one unambiguous, complete deal name.
        String evidence = normalize(subject) + "\n" + normalize(SignalDetector.currentText(body));
        var matches = open.stream().filter(deal -> {
            String name = normalize(deal.getName());
            return !name.isBlank() && Pattern.compile("(?<![\\p{L}\\p{N}])" + Pattern.quote(name)
                    + "(?![\\p{L}\\p{N}])").matcher(evidence).find();
        }).toList();
        return matches.size() == 1 ? Optional.of(matches.get(0)) : Optional.empty();
    }

    private static String normalize(String text) {
        return text == null ? "" : text.strip().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
    }
}
