package com.foundercrm.prospect;

import com.foundercrm.activity.ActivityEntity;
import com.foundercrm.activity.ActivityRecorder;
import com.foundercrm.activity.ActivityRepository;
import com.foundercrm.auth.UserRepository;
import com.foundercrm.calendar.CalendarEventRepository;
import com.foundercrm.common.ApiException;
import com.foundercrm.common.PageResponse;
import com.foundercrm.common.Text;
import com.foundercrm.company.CompanyEntity;
import com.foundercrm.company.CompanyRepository;
import com.foundercrm.company.CompanyService;
import com.foundercrm.domain.ActivityType;
import com.foundercrm.domain.RelationshipStatus;
import com.foundercrm.email.EmailMessageRepository;
import com.foundercrm.email.EmailThreadEntity;
import com.foundercrm.email.EmailThreadRepository;
import com.foundercrm.opportunity.OpportunityEntity;
import com.foundercrm.opportunity.OpportunityRepository;
import com.foundercrm.security.WorkspaceContext;
import com.foundercrm.task.TaskRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
public class ProspectService {

    private final ProspectRepository prospects;
    private final CompanyRepository companies;
    private final CompanyService companyService;
    private final UserRepository users;
    private final ActivityRepository activities;
    private final ActivityRecorder activityRecorder;
    private final OpportunityRepository opportunities;
    private final TaskRepository tasks;
    private final CalendarEventRepository events;
    private final EmailThreadRepository threads;
    private final EmailMessageRepository messages;

    public ProspectService(ProspectRepository prospects, CompanyRepository companies, CompanyService companyService,
                           UserRepository users, ActivityRepository activities, ActivityRecorder activityRecorder,
                           OpportunityRepository opportunities, TaskRepository tasks, CalendarEventRepository events,
                           EmailThreadRepository threads, EmailMessageRepository messages) {
        this.prospects = prospects;
        this.companies = companies;
        this.companyService = companyService;
        this.users = users;
        this.activities = activities;
        this.activityRecorder = activityRecorder;
        this.opportunities = opportunities;
        this.tasks = tasks;
        this.events = events;
        this.threads = threads;
        this.messages = messages;
    }

    @Transactional(readOnly = true)
    public PageResponse<ProspectDtos.ProspectResponse> list(WorkspaceContext context, String query, String status,
                                                            UUID companyId, UUID ownerId, String tag, String sort,
                                                            boolean includeArchived, int page, int size) {
        Specification<ProspectEntity> spec = ProspectSpecifications.workspace(context.workspaceId());
        if (!includeArchived) {
            spec = spec.and(ProspectSpecifications.notArchived());
        }
        if (Text.blankToNull(status) != null) {
            spec = spec.and(ProspectSpecifications.status(parseStatus(status)));
        }
        if (companyId != null) {
            spec = spec.and(ProspectSpecifications.company(companyId));
        }
        if (ownerId != null) {
            spec = spec.and(ProspectSpecifications.owner(ownerId));
        }
        if (Text.blankToNull(tag) != null) {
            spec = spec.and(ProspectSpecifications.tag(tag.trim()));
        }
        if (Text.blankToNull(query) != null) {
            spec = spec.and(ProspectSpecifications.search(query.trim()));
        }
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        spec = spec.and("name".equalsIgnoreCase(sort)
                ? ProspectSpecifications.orderByName()
                : ProspectSpecifications.orderByRecentActivity());
        Page<ProspectEntity> result = prospects.findAll(spec, PageRequest.of(safePage, safeSize));
        Map<UUID, String> names = ownerNames(result.getContent());
        List<ProspectDtos.ProspectResponse> items = result.getContent().stream()
                .map(prospect -> toResponse(prospect, names))
                .toList();
        return PageResponse.of(result, items);
    }

    @Transactional(readOnly = true)
    public ProspectDtos.ProspectDetail detail(WorkspaceContext context, UUID id) {
        ProspectEntity prospect = require(context.workspaceId(), id);
        Map<UUID, String> names = ownerNames(List.of(prospect));
        List<ProspectDtos.LinkedOpportunity> linked = opportunities
                .findByWorkspaceAndProspect(context.workspaceId(), id).stream()
                .map(opportunity -> new ProspectDtos.LinkedOpportunity(
                        opportunity.getId(),
                        opportunity.getName(),
                        opportunity.getStage().getName(),
                        opportunity.getValueCents(),
                        opportunity.getStage().getClosedState().name()))
                .toList();
        List<ProspectDtos.LinkedTask> linkedTasks = tasks
                .findByWorkspaceIdAndProspectIdOrderByDueAtAsc(context.workspaceId(), id).stream()
                .map(task -> new ProspectDtos.LinkedTask(task.getId(), task.getTitle(), task.getDueAt(), task.getStatus().name()))
                .toList();
        List<ProspectDtos.LinkedMeeting> meetings = events
                .findByWorkspaceIdAndProspectIdOrderByStartsAtAsc(context.workspaceId(), id).stream()
                .map(event -> new ProspectDtos.LinkedMeeting(event.getId(), event.getTitle(), event.getStartsAt(), event.getEndsAt()))
                .toList();
        return new ProspectDtos.ProspectDetail(toResponse(prospect, names), linked, timeline(context, id), linkedTasks, meetings);
    }

    @Transactional(readOnly = true)
    public List<ProspectDtos.TimelineItem> timeline(WorkspaceContext context, UUID id) {
        require(context.workspaceId(), id);
        List<ProspectDtos.TimelineItem> items = new ArrayList<>();
        for (ActivityEntity activity : activities.findByWorkspaceIdAndProspectIdOrderByOccurredAtDesc(context.workspaceId(), id)) {
            items.add(new ProspectDtos.TimelineItem(
                    activity.getType().name(),
                    activity.getTitle(),
                    activity.getBody(),
                    activity.getOccurredAt(),
                    null));
        }
        for (EmailThreadEntity thread : threads.findByWorkspaceIdAndProspectIdOrderByLastMessageAtDesc(context.workspaceId(), id)) {
            messages.findByThreadIdOrderBySentAtAsc(thread.getId()).forEach(message -> items.add(new ProspectDtos.TimelineItem(
                    "EMAIL",
                    thread.getSubject(),
                    message.getBodyText(),
                    message.getSentAt(),
                    message.getDirection().name())));
        }
        items.sort(Comparator.comparing(ProspectDtos.TimelineItem::occurredAt).reversed());
        return items;
    }

    @Transactional
    public ProspectDtos.ProspectResponse create(WorkspaceContext context, ProspectDtos.SaveProspectRequest request) {
        ProspectEntity prospect = new ProspectEntity();
        prospect.setWorkspaceId(context.workspaceId());
        prospect.setOwnerId(context.userId());
        apply(context, prospect, request);
        prospects.save(prospect);
        activityRecorder.record(context.workspaceId(), context.userId(), prospect.getId(), null,
                ActivityType.SYSTEM, "Prospect added", prospect.displayName() + " was added to the workspace.", Instant.now());
        return toResponse(prospect, ownerNames(List.of(prospect)));
    }

    @Transactional
    public ProspectDtos.ProspectResponse update(WorkspaceContext context, UUID id, ProspectDtos.SaveProspectRequest request) {
        ProspectEntity prospect = require(context.workspaceId(), id);
        apply(context, prospect, request);
        return toResponse(prospect, ownerNames(List.of(prospect)));
    }

    @Transactional
    public ProspectDtos.ProspectResponse archive(WorkspaceContext context, UUID id) {
        ProspectEntity prospect = require(context.workspaceId(), id);
        prospect.setArchived(true);
        prospect.setRelationshipStatus(RelationshipStatus.ARCHIVED);
        activityRecorder.record(context.workspaceId(), context.userId(), prospect.getId(), null,
                ActivityType.SYSTEM, "Prospect archived", prospect.displayName() + " was archived.", Instant.now());
        return toResponse(prospect, ownerNames(List.of(prospect)));
    }

    @Transactional
    public void delete(WorkspaceContext context, UUID id) {
        ProspectEntity prospect = require(context.workspaceId(), id);
        for (OpportunityEntity opportunity : opportunities.findByWorkspaceAndProspect(context.workspaceId(), id)) {
            opportunity.getProspects().removeIf(linked -> linked.getId().equals(id));
        }
        activities.deleteByWorkspaceIdAndProspectId(context.workspaceId(), id);
        tasks.findByWorkspaceIdAndProspectIdOrderByDueAtAsc(context.workspaceId(), id)
                .forEach(task -> task.setProspectId(null));
        events.findByWorkspaceIdAndProspectIdOrderByStartsAtAsc(context.workspaceId(), id)
                .forEach(event -> event.setProspectId(null));
        threads.findByWorkspaceIdAndProspectIdOrderByLastMessageAtDesc(context.workspaceId(), id)
                .forEach(thread -> thread.setProspectId(null));
        prospects.delete(prospect);
    }

    @Transactional
    public ProspectDtos.TimelineItem addNote(WorkspaceContext context, UUID id, String body) {
        ProspectEntity prospect = require(context.workspaceId(), id);
        var activity = activityRecorder.record(context.workspaceId(), context.userId(), prospect.getId(), null,
                ActivityType.NOTE, "Note", body.trim(), Instant.now());
        return new ProspectDtos.TimelineItem(activity.getType().name(), activity.getTitle(), activity.getBody(), activity.getOccurredAt(), null);
    }

    @Transactional(readOnly = true)
    public List<ProspectDtos.DuplicateGroup> duplicates(WorkspaceContext context) {
        List<ProspectEntity> all = prospects.findByWorkspaceIdAndArchivedFalse(context.workspaceId());
        Map<UUID, String> names = ownerNames(all);
        Map<String, List<ProspectEntity>> byEmail = new LinkedHashMap<>();
        Map<String, List<ProspectEntity>> byIdentity = new LinkedHashMap<>();
        for (ProspectEntity prospect : all) {
            if (prospect.getEmail() != null) {
                byEmail.computeIfAbsent(prospect.getEmail().toLowerCase(Locale.ROOT), key -> new ArrayList<>()).add(prospect);
            }
            String company = prospect.getCompany() == null ? "" : prospect.getCompany().getName().toLowerCase(Locale.ROOT);
            String identity = (prospect.getFirstName() + " " + prospect.getLastName()).toLowerCase(Locale.ROOT) + "|" + company;
            byIdentity.computeIfAbsent(identity, key -> new ArrayList<>()).add(prospect);
        }
        List<ProspectDtos.DuplicateGroup> groups = new ArrayList<>();
        byEmail.forEach((email, group) -> {
            if (group.size() > 1) {
                groups.add(new ProspectDtos.DuplicateGroup(
                        "Shared email " + email,
                        group.stream().map(prospect -> toResponse(prospect, names)).toList()));
            }
        });
        byIdentity.forEach((identity, group) -> {
            if (group.size() > 1 && group.get(0).getCompany() != null
                    && group.stream().map(ProspectEntity::getEmail).distinct().count() > 1) {
                groups.add(new ProspectDtos.DuplicateGroup(
                        "Same name at " + group.get(0).getCompany().getName(),
                        group.stream().map(prospect -> toResponse(prospect, names)).toList()));
            }
        });
        return groups;
    }

    @Transactional
    public ProspectDtos.ImportResult importCsv(WorkspaceContext context, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw ApiException.badRequest("Choose a CSV file to import.");
        }
        int created = 0;
        List<String> errors = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
            String headerLine = reader.readLine();
            if (headerLine == null) {
                throw ApiException.badRequest("The CSV file is empty.");
            }
            List<String> headers = parseCsvLine(stripBom(headerLine));
            Map<String, Integer> columns = new HashMap<>();
            for (int i = 0; i < headers.size(); i++) {
                columns.put(headers.get(i).trim().toLowerCase(Locale.ROOT), i);
            }
            if (!columns.containsKey("firstname") && !columns.containsKey("first_name") && !columns.containsKey("first name")) {
                throw ApiException.badRequest("The CSV needs a first name column.");
            }
            String line;
            int row = 1;
            while ((line = reader.readLine()) != null) {
                row++;
                if (line.isBlank()) {
                    continue;
                }
                if (created + errors.size() >= 500) {
                    errors.add("Stopped after 500 data rows.");
                    break;
                }
                try {
                    List<String> cells = parseCsvLine(line);
                    String first = cell(cells, columns, "firstname", "first_name", "first name");
                    String last = cell(cells, columns, "lastname", "last_name", "last name");
                    if (Text.blankToNull(first) == null || Text.blankToNull(last) == null) {
                        errors.add("Row " + row + ": first and last name are required.");
                        continue;
                    }
                    ProspectDtos.SaveProspectRequest request = new ProspectDtos.SaveProspectRequest(
                            first,
                            last,
                            cell(cells, columns, "email", "email address"),
                            cell(cells, columns, "phone", "phone number"),
                            cell(cells, columns, "jobtitle", "job_title", "title", "job title"),
                            null,
                            cell(cells, columns, "company", "company name"),
                            cell(cells, columns, "industry"),
                            cell(cells, columns, "website"),
                            cell(cells, columns, "location"),
                            cell(cells, columns, "leadsource", "lead_source", "source", "lead source"),
                            defaultStatus(cell(cells, columns, "status", "relationship_status", "relationship status")),
                            splitTags(cell(cells, columns, "tags")),
                            cell(cells, columns, "notes"));
                    create(context, request);
                    created++;
                } catch (RuntimeException exception) {
                    errors.add("Row " + row + ": " + exception.getMessage());
                }
            }
        } catch (ApiException exception) {
            throw exception;
        } catch (Exception exception) {
            throw ApiException.badRequest("The CSV file could not be read.");
        }
        return new ProspectDtos.ImportResult(created, errors.size(), errors);
    }

    ProspectEntity require(UUID workspaceId, UUID id) {
        return prospects.findByIdAndWorkspaceId(id, workspaceId)
                .orElseThrow(() -> ApiException.notFound("Prospect not found."));
    }

    private void apply(WorkspaceContext context, ProspectEntity prospect, ProspectDtos.SaveProspectRequest request) {
        prospect.setFirstName(request.firstName().trim());
        prospect.setLastName(request.lastName().trim());
        prospect.setEmail(Text.lower(request.email()));
        prospect.setPhone(Text.blankToNull(request.phone()));
        prospect.setJobTitle(Text.blankToNull(request.jobTitle()));
        prospect.setIndustry(Text.blankToNull(request.industry()));
        prospect.setWebsite(Text.blankToNull(request.website()));
        prospect.setLocation(Text.blankToNull(request.location()));
        prospect.setLeadSource(Text.blankToNull(request.leadSource()));
        prospect.setNotes(Text.blankToNull(request.notes()));
        RelationshipStatus status = parseStatus(request.relationshipStatus());
        prospect.setRelationshipStatus(status);
        prospect.setArchived(status == RelationshipStatus.ARCHIVED);
        prospect.getTags().clear();
        if (request.tags() != null) {
            request.tags().stream()
                    .map(Text::blankToNull)
                    .filter(tag -> tag != null)
                    .map(tag -> tag.toLowerCase(Locale.ROOT))
                    .forEach(prospect.getTags()::add);
        }
        if (request.companyId() != null) {
            CompanyEntity company = companies.findByIdAndWorkspaceId(request.companyId(), context.workspaceId())
                    .orElseThrow(() -> ApiException.badRequest("That company is not in this workspace."));
            prospect.setCompany(company);
            fillFromCompany(prospect, company);
        } else if (Text.blankToNull(request.companyName()) != null) {
            CompanyEntity company = companyService.findOrCreate(
                    context.workspaceId(),
                    request.companyName(),
                    request.industry(),
                    request.website(),
                    request.location());
            prospect.setCompany(company);
        } else {
            prospect.setCompany(null);
        }
    }

    private void fillFromCompany(ProspectEntity prospect, CompanyEntity company) {
        if (prospect.getIndustry() == null) {
            prospect.setIndustry(company.getIndustry());
        }
        if (prospect.getWebsite() == null) {
            prospect.setWebsite(company.getWebsite());
        }
        if (prospect.getLocation() == null) {
            prospect.setLocation(company.getLocation());
        }
    }

    private Map<UUID, String> ownerNames(List<ProspectEntity> rows) {
        List<UUID> ids = rows.stream().map(ProspectEntity::getOwnerId).filter(id -> id != null).distinct().toList();
        Map<UUID, String> names = new HashMap<>();
        users.findAllById(ids).forEach(user -> names.put(user.getId(), user.getFullName()));
        return names;
    }

    static ProspectDtos.ProspectResponse toResponse(ProspectEntity prospect, Map<UUID, String> names) {
        CompanyEntity company = prospect.getCompany();
        return new ProspectDtos.ProspectResponse(
                prospect.getId(),
                prospect.getFirstName(),
                prospect.getLastName(),
                prospect.getEmail(),
                prospect.getPhone(),
                prospect.getJobTitle(),
                company == null ? null : company.getId(),
                company == null ? null : company.getName(),
                prospect.getIndustry() != null ? prospect.getIndustry() : company == null ? null : company.getIndustry(),
                prospect.getWebsite() != null ? prospect.getWebsite() : company == null ? null : company.getWebsite(),
                prospect.getLocation() != null ? prospect.getLocation() : company == null ? null : company.getLocation(),
                prospect.getLeadSource(),
                prospect.getRelationshipStatus().name(),
                prospect.getTags().stream().sorted().toList(),
                prospect.getNotes(),
                prospect.isArchived(),
                prospect.getLastContactedAt(),
                prospect.getLastActivityAt(),
                prospect.getCreatedAt(),
                prospect.getOwnerId(),
                prospect.getOwnerId() == null ? null : names.get(prospect.getOwnerId()));
    }

    private RelationshipStatus parseStatus(String value) {
        try {
            return RelationshipStatus.valueOf(value.trim().toUpperCase(Locale.ROOT).replace(' ', '_'));
        } catch (Exception exception) {
            throw ApiException.badRequest("Relationship status must be NEW, ACTIVE, NURTURING, CUSTOMER, or ARCHIVED.");
        }
    }

    private String defaultStatus(String value) {
        return Text.blankToNull(value) == null ? "NEW" : value;
    }

    private List<String> splitTags(String value) {
        if (Text.blankToNull(value) == null) {
            return List.of();
        }
        return List.of(value.split("[|;]"));
    }

    private String cell(List<String> cells, Map<String, Integer> columns, String... keys) {
        for (String key : keys) {
            Integer index = columns.get(key);
            if (index != null && index < cells.size()) {
                return cells.get(index);
            }
        }
        return null;
    }

    private String stripBom(String value) {
        if (!value.isEmpty() && value.charAt(0) == '\uFEFF') {
            return value.substring(1);
        }
        return value;
    }

    static List<String> parseCsvLine(String line) {
        List<String> cells = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < line.length(); i++) {
            char ch = line.charAt(i);
            if (quoted) {
                if (ch == '"') {
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') {
                        current.append('"');
                        i++;
                    } else {
                        quoted = false;
                    }
                } else {
                    current.append(ch);
                }
            } else if (ch == '"') {
                quoted = true;
            } else if (ch == ',') {
                cells.add(current.toString().trim());
                current.setLength(0);
            } else {
                current.append(ch);
            }
        }
        cells.add(current.toString().trim());
        return cells;
    }

}
