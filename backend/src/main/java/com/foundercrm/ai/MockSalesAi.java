package com.foundercrm.ai;

import com.foundercrm.common.Text;

import java.util.ArrayList;
import java.util.List;

public class MockSalesAi implements SalesAi {

    @Override
    public String providerName() {
        return "mock";
    }

    @Override
    public AssistantCompletion respond(String question, AssistantContext context) {
        List<SuggestedAction> actions = new ArrayList<>();
        context.recommendations().stream().limit(3).forEach(item -> actions.add(new SuggestedAction(
                "ACCEPT", item.title(), item.prospectId(), item.opportunityId(), item.recommendationId())));
        context.prospects().stream().limit(1).forEach(person -> actions.add(new SuggestedAction(
                "OPEN_PROSPECT", "Open " + person.name(), person.id(), null, null)));
        String answer = switch (context.intent()) {
            case "UNANSWERED" -> unanswered(context);
            case "SUMMARIZE" -> summarize(context);
            case "CLOSE" -> close(context);
            case "DRAFT" -> draftAnswer(context);
            case "STALLED" -> stalled(context);
            case "MEETINGS" -> meetings(context);
            case "WEEK" -> focus("this week", context);
            default -> focus("today", context);
        };
        return new AssistantCompletion(answer, actions);
    }

    @Override
    public EmailDraft draft(DraftContext context) {
        String name = context.prospectName() == null ? "there" : context.prospectName().split(" ")[0];
        String subject = "Following up";
        if (context.company() != null) {
            subject = "Following up — " + context.company();
        }
        StringBuilder body = new StringBuilder();
        body.append("Hi ").append(name).append(",\n\n");
        if (context.latestInboundExcerpt() != null) {
            body.append("Thanks for the note. I saw this in our thread: \"")
                    .append(Text.clip(context.latestInboundExcerpt(), 180))
                    .append("\"\n\n");
            body.append("I can pick this up from there");
        } else {
            body.append("I wanted to follow up on our conversation");
        }
        if (context.instruction() != null && !context.instruction().isBlank()) {
            body.append(" and keep the next note focused on ").append(context.instruction().trim());
        }
        body.append(".\n\n");
        body.append("What does a useful next step look like on your side?\n\n");
        body.append(context.senderName() == null ? "Alex" : context.senderName());
        return new EmailDraft(subject, body.toString());
    }

    @Override
    public InsightResult insight(InsightContext context) {
        if ((context.excerpts() == null || context.excerpts().isEmpty())
                && (context.activityTitles() == null || context.activityTitles().isEmpty())) {
            return new InsightResult(
                    "There is no conversation history for " + context.name() + " yet. Notes and synced emails will show up here.",
                    List.of(),
                    "Add a note or send a first message when you are ready.",
                    false);
        }
        List<String> signals = new ArrayList<>();
        if (context.excerpts() != null) {
            for (String excerpt : context.excerpts()) {
                SignalDetector.detect(excerpt).ifPresent(signal -> {
                    if (!signals.contains(signal.label())) {
                        signals.add(signal.label());
                    }
                });
            }
        }
        String latest = context.excerpts() == null || context.excerpts().isEmpty()
                ? context.activityTitles().get(0)
                : context.excerpts().get(0);
        String summary = context.name()
                + (context.company() == null ? "" : " at " + context.company())
                + " is " + context.status().toLowerCase() + ". "
                + (context.lastActivity() == null ? "There is no recorded activity date." : "Last activity " + context.lastActivity() + ".")
                + " Latest record: \"" + Text.clip(latest, 180) + "\"";
        String next = context.stale()
                ? "This relationship looks stale. A short check-in is the next useful move."
                : signals.isEmpty()
                ? "Review the latest message and decide whether a reply is owed."
                : "The latest thread includes " + signals.get(0) + ". Confirm the next step before changing the pipeline.";
        return new InsightResult(summary, signals, next, context.stale());
    }

    private String unanswered(AssistantContext context) {
        if (context.emails().isEmpty()) {
            return "I don't see an unanswered conversation in this workspace.";
        }
        StringBuilder builder = new StringBuilder("These conversations are still waiting:");
        for (SalesAi.Mail mail : context.emails().stream().limit(5).toList()) {
            builder.append("\n• ").append(mail.prospectName()).append(" — ").append(mail.subject());
            if (mail.excerpt() != null) {
                builder.append(" (“").append(Text.clip(mail.excerpt(), 90)).append("”)");
            }
        }
        return builder.toString();
    }

    private String summarize(AssistantContext context) {
        if (context.prospects().isEmpty()) {
            return "I couldn't find a prospect by that name in this workspace.";
        }
        Person person = context.prospects().get(0);
        StringBuilder builder = new StringBuilder();
        builder.append(person.name());
        if (person.company() != null) {
            builder.append(" at ").append(person.company());
        }
        if (person.title() != null) {
            builder.append(" (").append(person.title()).append(")");
        }
        builder.append(" is marked ").append(person.status()).append(".");
        if (context.emails().isEmpty()) {
            builder.append(" I don't have email in the workspace for this person.");
        } else {
            builder.append(" Recent messages:");
            for (SalesAi.Mail mail : context.emails().stream().limit(4).toList()) {
                builder.append("\n• ").append(mail.direction()).append(" ").append(mail.sentAt())
                        .append(": “").append(Text.clip(mail.excerpt(), 140)).append("”");
            }
        }
        return builder.toString();
    }

    private String close(AssistantContext context) {
        if (context.opportunities().isEmpty()) {
            return "I don't see open opportunities that look close to a decision.";
        }
        StringBuilder builder = new StringBuilder("These open deals are the furthest along, based on stage and value:");
        for (Deal deal : context.opportunities().stream().limit(5).toList()) {
            builder.append("\n• ").append(deal.name()).append(" — ").append(deal.stage())
                    .append(", $").append(deal.valueCents() / 100).append(", ").append(deal.probability()).append("%");
        }
        return builder.toString();
    }

    private String draftAnswer(AssistantContext context) {
        if (context.prospects().isEmpty()) {
            return "Tell me which prospect the draft is for. I won't invent a recipient.";
        }
        Person person = context.prospects().get(0);
        String excerpt = context.emails().isEmpty() ? null : context.emails().get(0).excerpt();
        EmailDraft draft = draft(new DraftContext("You", person.name(), person.company(), null, excerpt));
        return "Draft for " + person.name() + ":\n\nSubject: " + draft.subject() + "\n\n" + draft.body();
    }

    private String stalled(AssistantContext context) {
        List<Deal> stalled = context.opportunities().stream().filter(Deal::stale).toList();
        if (stalled.isEmpty()) {
            return "I don't see an open opportunity that has gone 14 days without activity.";
        }
        StringBuilder builder = new StringBuilder("These deals have had no activity for at least 14 days:");
        for (Deal deal : stalled) {
            builder.append("\n• ").append(deal.name());
            if (deal.company() != null) {
                builder.append(" (").append(deal.company()).append(")");
            }
            builder.append(" — ").append(deal.stage());
        }
        return builder.toString();
    }

    private String meetings(AssistantContext context) {
        if (context.meetings().isEmpty()) {
            return "I don't see a meeting in the upcoming window for this workspace.";
        }
        StringBuilder builder = new StringBuilder("Upcoming meetings on the calendar:");
        for (Item item : context.meetings()) {
            builder.append("\n• ").append(item.title());
            if (item.detail() != null) {
                builder.append(" — ").append(item.detail());
            }
        }
        return builder.toString();
    }

    private String focus(String window, AssistantContext context) {
        if (context.recommendations().isEmpty() && context.tasks().isEmpty() && context.meetings().isEmpty()) {
            return "Nothing in " + window + "'s records needs attention yet. Add prospects or refresh recommendations after new activity.";
        }
        StringBuilder builder = new StringBuilder("Here is what the current records support for ").append(window).append(":");
        for (Item item : context.recommendations().stream().limit(4).toList()) {
            builder.append("\n• ").append(item.title());
            if (item.detail() != null) {
                builder.append(" — ").append(Text.clip(item.detail(), 140));
            }
        }
        for (Item item : context.tasks().stream().limit(3).toList()) {
            builder.append("\n• Task: ").append(item.title());
        }
        for (Item item : context.meetings().stream().limit(3).toList()) {
            builder.append("\n• Meeting: ").append(item.title());
        }
        return builder.toString();
    }
}
