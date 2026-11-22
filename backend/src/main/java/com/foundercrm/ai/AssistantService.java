package com.foundercrm.ai;

import com.foundercrm.auth.UserRepository;
import com.foundercrm.calendar.CalendarEventRepository;
import com.foundercrm.common.ApiException;
import com.foundercrm.common.Text;
import com.foundercrm.domain.ClosedState;
import com.foundercrm.domain.RecommendationStatus;
import com.foundercrm.domain.TaskStatus;
import com.foundercrm.email.EmailMessageRepository;
import com.foundercrm.email.EmailThreadEntity;
import com.foundercrm.email.EmailThreadRepository;
import com.foundercrm.opportunity.OpportunityEntity;
import com.foundercrm.opportunity.OpportunityRepository;
import com.foundercrm.prospect.ProspectEntity;
import com.foundercrm.prospect.ProspectRepository;
import com.foundercrm.security.WorkspaceContext;
import com.foundercrm.task.TaskEntity;
import com.foundercrm.task.TaskRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class AssistantService {

    private final SalesAi salesAi;
    private final AssistantConversationRepository conversations;
    private final AssistantMessageRepository messages;
    private final ProspectRepository prospects;
    private final OpportunityRepository opportunities;
    private final TaskRepository tasks;
    private final CalendarEventRepository events;
    private final EmailThreadRepository threads;
    private final EmailMessageRepository emailMessages;
    private final RecommendationRepository recommendations;
    private final UserRepository users;

    public AssistantService(SalesAi salesAi, AssistantConversationRepository conversations, AssistantMessageRepository messages,
                            ProspectRepository prospects, OpportunityRepository opportunities, TaskRepository tasks,
                            CalendarEventRepository events, EmailThreadRepository threads, EmailMessageRepository emailMessages,
                            RecommendationRepository recommendations, UserRepository users) {
        this.salesAi = salesAi;
        this.conversations = conversations;
        this.messages = messages;
        this.prospects = prospects;
        this.opportunities = opportunities;
        this.tasks = tasks;
        this.events = events;
        this.threads = threads;
        this.emailMessages = emailMessages;
        this.recommendations = recommendations;
        this.users = users;
    }

    @Transactional(readOnly = true)
    public List<ConversationSummary> list(WorkspaceContext context) {
        return conversations.findTop20ByWorkspaceIdAndUserIdOrderByUpdatedAtDesc(context.workspaceId(), context.userId())
                .stream()
                .map(conversation -> new ConversationSummary(conversation.getId(), conversation.getTitle(), conversation.getUpdatedAt()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ChatMessage> history(WorkspaceContext context, UUID conversationId) {
        requireConversation(context, conversationId);
        return messages.findByConversationIdOrderByCreatedAtAsc(conversationId).stream()
                .map(message -> new ChatMessage(message.getId(), message.getRole(), message.getContent(), message.getCreatedAt()))
                .toList();
    }

    @Transactional
    public ChatResponse chat(WorkspaceContext context, UUID conversationId, String question) {
        String cleaned = Text.blankToNull(question);
        if (cleaned == null) {
            throw ApiException.badRequest("Ask a question first.");
        }
        AssistantConversationEntity conversation = conversationId == null
                ? newConversation(context, cleaned)
                : requireConversation(context, conversationId);
        saveMessage(conversation, "user", cleaned);
        SalesAi.AssistantContext assistantContext = buildContext(context.workspaceId(), cleaned);
        SalesAi.AssistantCompletion completion = salesAi.respond(cleaned, assistantContext);
        saveMessage(conversation, "assistant", completion.answer());
        conversation.setUpdatedAt(Instant.now());
        return new ChatResponse(
                conversation.getId(),
                salesAi.providerName(),
                completion.answer(),
                completion.actions(),
                history(context, conversation.getId()));
    }

    @Transactional(readOnly = true)
    public SalesAi.EmailDraft draft(WorkspaceContext context, UUID prospectId, String instruction) {
        ProspectEntity prospect = prospects.findByIdAndWorkspaceId(prospectId, context.workspaceId())
                .orElseThrow(() -> ApiException.notFound("Prospect not found."));
        String sender = users.findById(context.userId()).map(user -> user.getFullName()).orElse("Alex Rivera");
        String excerpt = latestInbound(context.workspaceId(), prospectId);
        return salesAi.draft(new SalesAi.DraftContext(
                sender,
                prospect.displayName(),
                prospect.getCompany() == null ? null : prospect.getCompany().getName(),
                Text.blankToNull(instruction),
                excerpt));
    }

    @Transactional(readOnly = true)
    public InsightView insight(WorkspaceContext context, UUID prospectId) {
        ProspectEntity prospect = prospects.findByIdAndWorkspaceId(prospectId, context.workspaceId())
                .orElseThrow(() -> ApiException.notFound("Prospect not found."));
        List<String> excerpts = new ArrayList<>();
        for (EmailThreadEntity thread : threads.findByWorkspaceIdAndProspectIdOrderByLastMessageAtDesc(context.workspaceId(), prospectId)) {
            emailMessages.findByThreadIdOrderBySentAtAsc(thread.getId()).forEach(message -> excerpts.add(message.getBodyText()));
        }
        List<String> limitedExcerpts = excerpts.stream().skip(Math.max(0, excerpts.size() - 6)).map(text -> Text.clip(text, 280)).toList();
        Instant last = prospect.getLastActivityAt();
        boolean stale = last != null && last.isBefore(Instant.now().minus(14, ChronoUnit.DAYS));
        List<String> activityTitles = List.of();
        SalesAi.InsightResult result = salesAi.insight(new SalesAi.InsightContext(
                prospect.displayName(),
                prospect.getCompany() == null ? null : prospect.getCompany().getName(),
                prospect.getJobTitle(),
                prospect.getRelationshipStatus().name(),
                last == null ? null : last.toString(),
                stale,
                limitedExcerpts,
                activityTitles));
        return new InsightView(salesAi.providerName(), result.summary(), result.signals(), result.nextAction(), result.stale());
    }

    private SalesAi.AssistantContext buildContext(UUID workspaceId, String question) {
        String intent = intent(question);
        List<ProspectEntity> all = prospects.findByWorkspaceIdAndArchivedFalse(workspaceId);
        List<ProspectEntity> named = all.stream().filter(prospect -> mentioned(question, prospect)).limit(4).toList();
        List<ProspectEntity> people = named.isEmpty() && ("SUMMARIZE".equals(intent) || "DRAFT".equals(intent))
                ? List.of()
                : named.isEmpty() ? all.stream().limit(6).toList() : named;
        if ("SUMMARIZE".equals(intent) || "DRAFT".equals(intent)) {
            people = named;
        }
        List<SalesAi.Person> personViews = people.stream()
                .map(prospect -> new SalesAi.Person(
                        prospect.getId(),
                        prospect.displayName(),
                        prospect.getCompany() == null ? null : prospect.getCompany().getName(),
                        prospect.getJobTitle(),
                        prospect.getRelationshipStatus().name(),
                        prospect.getLastActivityAt() == null ? null : prospect.getLastActivityAt().toString()))
                .toList();
        List<OpportunityEntity> deals = opportunities.findBoard(workspaceId);
        List<SalesAi.Deal> dealViews = deals.stream()
                .filter(deal -> deal.getStage().getClosedState() == ClosedState.OPEN)
                .filter(deal -> !"CLOSE".equals(intent) || isLateStage(deal))
                .sorted(Comparator.comparingLong((OpportunityEntity deal) -> deal.getValueCents() * (deal.getProbability() == null ? 0 : deal.getProbability())).reversed())
                .limit(6)
                .map(deal -> {
                    Instant last = deal.getLastActivityAt() == null ? deal.getCreatedAt() : deal.getLastActivityAt();
                    boolean stale = last != null && last.isBefore(Instant.now().minus(14, ChronoUnit.DAYS));
                    return new SalesAi.Deal(deal.getId(), deal.getName(),
                            deal.getCompany() == null ? null : deal.getCompany().getName(),
                            deal.getStage().getName(), deal.getValueCents(),
                            deal.getProbability() == null ? deal.getStage().getProbability() : deal.getProbability(),
                            stale);
                })
                .toList();
        Instant now = Instant.now();
        List<SalesAi.Item> taskViews = tasks.findByWorkspaceIdOrderByDueAtAsc(workspaceId).stream()
                .filter(task -> task.getStatus() == TaskStatus.OPEN)
                .filter(task -> task.getDueAt() == null || task.getDueAt().isBefore(now.plus(7, ChronoUnit.DAYS)))
                .limit(6)
                .map(task -> new SalesAi.Item(task.getId(), task.getTitle(), task.getDueAt() == null ? null : task.getDueAt().toString(),
                        task.getProspectId(), task.getOpportunityId(), null))
                .toList();
        Instant meetingEnd = "MEETINGS".equals(intent) ? now.plus(2, ChronoUnit.DAYS) : now.plus(7, ChronoUnit.DAYS);
        List<SalesAi.Item> meetingViews = events.findByWorkspaceIdAndStartsAtBetweenOrderByStartsAtAsc(workspaceId, now.minus(1, ChronoUnit.HOURS), meetingEnd)
                .stream()
                .limit(6)
                .map(event -> new SalesAi.Item(event.getId(), event.getTitle(), event.getStartsAt().toString(), event.getProspectId(), event.getOpportunityId(), null))
                .toList();
        List<SalesAi.Mail> mail = relevantMail(workspaceId, intent, people);
        List<SalesAi.Item> recs = recommendations.findByWorkspaceIdAndStatusOrderByCreatedAtDesc(workspaceId, RecommendationStatus.PENDING)
                .stream()
                .limit(6)
                .map(recommendation -> new SalesAi.Item(recommendation.getId(), recommendation.getTitle(), recommendation.getExplanation(),
                        recommendation.getProspectId(), recommendation.getOpportunityId(), recommendation.getId()))
                .toList();
        return new SalesAi.AssistantContext(intent, personViews, dealViews, taskViews, meetingViews, mail, recs);
    }

    private List<SalesAi.Mail> relevantMail(UUID workspaceId, String intent, List<ProspectEntity> people) {
        List<UUID> ids = people.stream().map(ProspectEntity::getId).toList();
        List<EmailThreadEntity> source = threads.findByWorkspaceIdOrderByLastMessageAtDesc(workspaceId).stream()
                .filter(thread -> "UNANSWERED".equals(intent)
                        ? thread.isUnanswered()
                        : ids.isEmpty() || ids.contains(thread.getProspectId()))
                .limit(6)
                .toList();
        List<SalesAi.Mail> mail = new ArrayList<>();
        for (EmailThreadEntity thread : source) {
            var threadMessages = emailMessages.findByThreadIdOrderBySentAtAsc(thread.getId());
            if (threadMessages.isEmpty()) {
                continue;
            }
            var last = threadMessages.get(threadMessages.size() - 1);
            String name = prospects.findById(thread.getProspectId() == null ? UUID.randomUUID() : thread.getProspectId())
                    .map(ProspectEntity::displayName).orElse("Unknown");
            mail.add(new SalesAi.Mail(thread.getProspectId(), name, thread.getSubject(), last.getDirection().name(),
                    last.getSentAt().toString(), Text.clip(last.getBodyText(), 220)));
        }
        return mail;
    }

    private String latestInbound(UUID workspaceId, UUID prospectId) {
        return threads.findByWorkspaceIdAndProspectIdOrderByLastMessageAtDesc(workspaceId, prospectId).stream()
                .flatMap(thread -> emailMessages.findByThreadIdOrderBySentAtAsc(thread.getId()).stream())
                .filter(message -> message.getDirection().name().equals("INBOUND"))
                .reduce((first, second) -> second)
                .map(message -> message.getBodyText())
                .orElse(null);
    }

    private boolean isLateStage(OpportunityEntity deal) {
        String name = deal.getStage().getName().toLowerCase(Locale.ROOT);
        return name.contains("proposal") || name.contains("negotiation") || name.contains("meeting");
    }

    private boolean mentioned(String question, ProspectEntity prospect) {
        String q = question.toLowerCase(Locale.ROOT);
        return q.contains(prospect.getFirstName().toLowerCase(Locale.ROOT))
                || q.contains(prospect.getLastName().toLowerCase(Locale.ROOT));
    }

    private String intent(String question) {
        String q = question.toLowerCase(Locale.ROOT);
        if (q.contains("haven't responded") || q.contains("have not responded") || q.contains("no reply") || q.contains("unanswered") || q.contains("hasn't responded")) {
            return "UNANSWERED";
        }
        if (q.contains("summar")) {
            return "SUMMARIZE";
        }
        if (q.contains("likely") || q.contains("to close")) {
            return "CLOSE";
        }
        if (q.contains("draft") || q.contains("write ")) {
            return "DRAFT";
        }
        if (q.contains("stall") || q.contains("stale") || q.contains("quiet")) {
            return "STALLED";
        }
        if (q.contains("meeting")) {
            return "MEETINGS";
        }
        if (q.contains("week")) {
            return "WEEK";
        }
        return "TODAY";
    }

    private AssistantConversationEntity newConversation(WorkspaceContext context, String question) {
        AssistantConversationEntity conversation = new AssistantConversationEntity();
        conversation.setWorkspaceId(context.workspaceId());
        conversation.setUserId(context.userId());
        conversation.setTitle(Text.clip(question, 80));
        return conversations.save(conversation);
    }

    private AssistantConversationEntity requireConversation(WorkspaceContext context, UUID id) {
        return conversations.findByIdAndWorkspaceIdAndUserId(id, context.workspaceId(), context.userId())
                .orElseThrow(() -> ApiException.notFound("Conversation not found."));
    }

    private void saveMessage(AssistantConversationEntity conversation, String role, String content) {
        AssistantMessageEntity message = new AssistantMessageEntity();
        message.setConversationId(conversation.getId());
        message.setWorkspaceId(conversation.getWorkspaceId());
        message.setRole(role);
        message.setContent(content);
        messages.save(message);
    }

    public record ConversationSummary(UUID id, String title, Instant updatedAt) {
    }

    public record ChatMessage(UUID id, String role, String content, Instant createdAt) {
    }

    public record ChatResponse(UUID conversationId, String provider, String answer, List<SalesAi.SuggestedAction> actions, List<ChatMessage> messages) {
    }

    public record InsightView(String provider, String summary, List<String> signals, String nextAction, boolean stale) {
    }
}
