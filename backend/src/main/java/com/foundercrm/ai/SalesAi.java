package com.foundercrm.ai;

import java.util.List;
import java.util.UUID;

public interface SalesAi {

    String providerName();

    AssistantCompletion respond(String question, AssistantContext context);

    EmailDraft draft(DraftContext context);

    InsightResult insight(InsightContext context);

    record AssistantCompletion(String answer, List<SuggestedAction> actions) {
    }

    record SuggestedAction(String type, String label, UUID prospectId, UUID opportunityId, UUID recommendationId) {
    }

    record EmailDraft(String subject, String body) {
    }

    record InsightResult(String summary, List<String> signals, String nextAction, boolean stale) {
    }

    record AssistantContext(
            String intent,
            List<Person> prospects,
            List<Deal> opportunities,
            List<Item> tasks,
            List<Item> meetings,
            List<Mail> emails,
            List<Item> recommendations
    ) {
    }

    record Person(UUID id, String name, String company, String title, String status, String lastActivity) {
    }

    record Deal(UUID id, String name, String company, String stage, long valueCents, int probability, boolean stale) {
    }

    record Item(UUID id, String title, String detail, UUID prospectId, UUID opportunityId, UUID recommendationId) {
    }

    record Mail(UUID prospectId, String prospectName, String subject, String direction, String sentAt, String excerpt) {
    }

    record DraftContext(String senderName, String prospectName, String company, String instruction, String latestInboundExcerpt) {
    }

    record InsightContext(
            String name,
            String company,
            String title,
            String status,
            String lastActivity,
            boolean stale,
            List<String> excerpts,
            List<String> activityTitles
    ) {
    }
}
