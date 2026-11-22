package com.foundercrm.demo;

import com.foundercrm.activity.ActivityEntity;
import com.foundercrm.activity.ActivityRepository;
import com.foundercrm.ai.RecommendationService;
import com.foundercrm.auth.AuthService;
import com.foundercrm.auth.UserEntity;
import com.foundercrm.auth.UserRepository;
import com.foundercrm.calendar.CalendarConnectionEntity;
import com.foundercrm.calendar.CalendarConnectionRepository;
import com.foundercrm.calendar.CalendarEventEntity;
import com.foundercrm.calendar.CalendarEventRepository;
import com.foundercrm.company.CompanyEntity;
import com.foundercrm.company.CompanyRepository;
import com.foundercrm.domain.ActivityType;
import com.foundercrm.domain.ConnectionStatus;
import com.foundercrm.domain.DeliveryState;
import com.foundercrm.domain.EmailDirection;
import com.foundercrm.domain.ProviderType;
import com.foundercrm.domain.RelationshipStatus;
import com.foundercrm.domain.TaskSource;
import com.foundercrm.domain.TaskStatus;
import com.foundercrm.email.EmailConnectionEntity;
import com.foundercrm.email.EmailConnectionRepository;
import com.foundercrm.email.EmailMessageEntity;
import com.foundercrm.email.EmailMessageRepository;
import com.foundercrm.email.EmailThreadEntity;
import com.foundercrm.email.EmailThreadRepository;
import com.foundercrm.integration.SyncStateEntity;
import com.foundercrm.integration.SyncStateRepository;
import com.foundercrm.opportunity.OpportunityEntity;
import com.foundercrm.opportunity.OpportunityRepository;
import com.foundercrm.opportunity.PipelineStageEntity;
import com.foundercrm.opportunity.PipelineStageRepository;
import com.foundercrm.prospect.ProspectEntity;
import com.foundercrm.prospect.ProspectRepository;
import com.foundercrm.task.TaskEntity;
import com.foundercrm.task.TaskRepository;
import com.foundercrm.workspace.WorkspaceEntity;
import com.foundercrm.workspace.WorkspaceService;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Component
@ConditionalOnProperty(prefix = "app.demo", name = "seed", havingValue = "true", matchIfMissing = true)
public class DemoDataSeeder implements ApplicationRunner {

    private static final ZoneId ZONE = ZoneId.of("America/New_York");

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final WorkspaceService workspaces;
    private final CompanyRepository companies;
    private final ProspectRepository prospects;
    private final PipelineStageRepository stages;
    private final OpportunityRepository opportunities;
    private final ActivityRepository activities;
    private final EmailConnectionRepository emailConnections;
    private final EmailThreadRepository threads;
    private final EmailMessageRepository messages;
    private final CalendarConnectionRepository calendarConnections;
    private final CalendarEventRepository events;
    private final TaskRepository tasks;
    private final SyncStateRepository syncStates;
    private final RecommendationService recommendations;

    public DemoDataSeeder(UserRepository users, PasswordEncoder passwordEncoder, WorkspaceService workspaces,
                          CompanyRepository companies, ProspectRepository prospects, PipelineStageRepository stages,
                          OpportunityRepository opportunities, ActivityRepository activities,
                          EmailConnectionRepository emailConnections, EmailThreadRepository threads,
                          EmailMessageRepository messages, CalendarConnectionRepository calendarConnections,
                          CalendarEventRepository events, TaskRepository tasks, SyncStateRepository syncStates,
                          RecommendationService recommendations) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.workspaces = workspaces;
        this.companies = companies;
        this.prospects = prospects;
        this.stages = stages;
        this.opportunities = opportunities;
        this.activities = activities;
        this.emailConnections = emailConnections;
        this.threads = threads;
        this.messages = messages;
        this.calendarConnections = calendarConnections;
        this.events = events;
        this.tasks = tasks;
        this.syncStates = syncStates;
        this.recommendations = recommendations;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (users.findByEmailIgnoreCase(AuthService.DEMO_EMAIL).isPresent()) {
            return;
        }
        UserEntity alex = new UserEntity();
        alex.setEmail(AuthService.DEMO_EMAIL);
        alex.setFullName("Alex Rivera");
        alex.setPasswordHash(passwordEncoder.encode("demo1234"));
        users.save(alex);

        WorkspaceEntity workspace = workspaces.createForOwner(alex, "Lumenpath");
        workspace.setOnboardingCompleted(true);
        UUID ws = workspace.getId();
        UUID owner = alex.getId();

        CompanyEntity northstar = company(ws, "Northstar Labs", "Climate analytics", "https://northstarlabs.example", "Austin, TX");
        CompanyEntity harbor = company(ws, "Harbor & Co", "Professional services", "https://harborandco.example", "Boston, MA");
        CompanyEntity brightline = company(ws, "Brightline Health", "Healthcare operations", "https://brightlinehealth.example", "Denver, CO");
        CompanyEntity kitefield = company(ws, "Kitefield", "Developer tools", "https://kitefield.example", "San Francisco, CA");
        CompanyEntity copperline = company(ws, "Copperline Logistics", "Logistics", "https://copperline.example", "Chicago, IL");
        CompanyEntity vellum = company(ws, "Vellum Studio", "Design studio", "https://vellumstudio.example", "Portland, OR");
        CompanyEntity atlas = company(ws, "Atlas Freight", "Freight", "https://atlasfreight.example", "Seattle, WA");
        CompanyEntity sable = company(ws, "Sable Payments", "Fintech", "https://sablepayments.example", "New York, NY");
        CompanyEntity juniper = company(ws, "Juniper Schools", "Education", "https://juniperschools.example", "Minneapolis, MN");
        CompanyEntity redwood = company(ws, "Redwood Climate", "Climate", "https://redwoodclimate.example", "Oakland, CA");

        ProspectEntity olivia = person(ws, northstar, owner, "Olivia", "Chen", "olivia.chen@northstarlabs.example", "VP Operations", "512-555-0148", "Outbound", RelationshipStatus.ACTIVE, "Champion for the ops rollout.", "champion");
        ProspectEntity noah = person(ws, northstar, owner, "Noah", "Patel", "noah.patel@northstarlabs.example", "Head of RevOps", "512-555-0172", "Referral", RelationshipStatus.ACTIVE, "Asked to be looped into expansion planning.", "evaluator");
        person(ws, northstar, owner, "Noah P.", "Patel", "noah.patel@northstarlabs.example", "RevOps", "512-555-0172", "Import", RelationshipStatus.NEW, "Possible duplicate imported from a conference list.", "duplicate");
        ProspectEntity marcus = person(ws, harbor, owner, "Marcus", "Hale", "marcus.hale@harborandco.example", "Managing Partner", "617-555-0114", "Conference", RelationshipStatus.NURTURING, "Partners are in a planning cycle.", "economic-buyer");
        ProspectEntity priya = person(ws, brightline, owner, "Priya", "Shah", "priya.shah@brightlinehealth.example", "COO", "303-555-0190", "Referral", RelationshipStatus.ACTIVE, "Reviewing the proposal with IT.", "economic-buyer");
        ProspectEntity elena = person(ws, brightline, owner, "Elena", "Voss", "elena.voss@brightlinehealth.example", "Director of IT", "303-555-0166", "Referral", RelationshipStatus.ACTIVE, "Owns the security review.", "security");
        ProspectEntity jonah = person(ws, kitefield, owner, "Jonah", "Brooks", "jonah.brooks@kitefield.example", "Founder", "415-555-0133", "Website", RelationshipStatus.NURTURING, "Interested after their launch window.", "champion");
        ProspectEntity samira = person(ws, kitefield, owner, "Samira", "Quinn", "samira.quinn@kitefield.example", "Head of Product", "415-555-0188", "Website", RelationshipStatus.ACTIVE, "Wants a one-squad pilot.", "evaluator");
        ProspectEntity caleb = person(ws, copperline, owner, "Caleb", "Ortiz", "caleb.ortiz@copperline.example", "VP Supply Chain", "312-555-0104", "Outbound", RelationshipStatus.NEW, "Intro has not been answered.", "stalled");
        ProspectEntity hannah = person(ws, copperline, owner, "Hannah", "Ivers", "hannah.ivers@copperline.example", "Operations Manager", "312-555-0155", "Outbound", RelationshipStatus.NEW, "Works with Caleb on the pilot shortlist.", "evaluator");
        ProspectEntity leo = person(ws, vellum, owner, "Leo", "Park", "leo.park@vellumstudio.example", "Creative Director", "503-555-0121", "Website", RelationshipStatus.NURTURING, "Asked to pause until a tools review.", "nurture");
        person(ws, vellum, owner, "Grace", "Kim", "grace.kim@vellumstudio.example", "Producer", "503-555-0194", "Website", RelationshipStatus.NEW, "Produces client onboarding.", "evaluator");
        ProspectEntity andre = person(ws, atlas, owner, "Andre", "Wilson", "andre.wilson@atlasfreight.example", "Director of Ops", "206-555-0181", "Conference", RelationshipStatus.ACTIVE, "Introduced procurement.", "champion");
        ProspectEntity nina = person(ws, sable, owner, "Nina", "Kapoor", "nina.kapoor@sablepayments.example", "CFO", "212-555-0142", "Referral", RelationshipStatus.ACTIVE, "Legal is reviewing the DPA.", "economic-buyer");
        person(ws, sable, owner, "Owen", "Blake", "owen.blake@sablepayments.example", "Controller", "212-555-0160", "Referral", RelationshipStatus.ACTIVE, "Checking payment terms.", "finance");
        ProspectEntity maya = person(ws, juniper, owner, "Maya", "Okonkwo", "maya.okonkwo@juniperschools.example", "Superintendent", "612-555-0119", "Outbound", RelationshipStatus.ACTIVE, "Wants a district demo, date not fixed.", "economic-buyer");
        person(ws, juniper, owner, "Felix", "Hart", "felix.hart@juniperschools.example", "IT Manager", "612-555-0177", "Outbound", RelationshipStatus.NEW, "Will join the district demo.", "security");
        ProspectEntity sarah = person(ws, redwood, owner, "Sarah", "Lin", "sarah.lin@redwoodclimate.example", "Director of Partnerships", "510-555-0138", "Referral", RelationshipStatus.ACTIVE, "Sharing the briefing concept with Theo.", "champion");
        ProspectEntity theo = person(ws, redwood, owner, "Theo", "Nguyen", "theo.nguyen@redwoodclimate.example", "Chief of Staff", "510-555-0129", "Referral", RelationshipStatus.ACTIVE, "Joining Thursday's call.", "evaluator");
        ProspectEntity riley = person(ws, harbor, owner, "Riley", "Adams", "riley.adams@harborandco.example", "Sales Lead", "617-555-0186", "Referral", RelationshipStatus.CUSTOMER, "Second team is live.", "customer");
        person(ws, northstar, owner, "Camille", "Dubois", "camille.dubois@northstarlabs.example", "Customer Success", "512-555-0108", "Referral", RelationshipStatus.ACTIVE, "Cares about onboarding time.", "evaluator");
        person(ws, harbor, owner, "Ben", "Carter", "ben.carter@harborandco.example", "Advisor", "617-555-0199", "Conference", RelationshipStatus.NURTURING, "Advises Marcus on tooling.", "evaluator");
        ProspectEntity aisha = person(ws, atlas, owner, "Aisha", "Rahman", "aisha.rahman@atlasfreight.example", "Procurement", "206-555-0144", "Conference", RelationshipStatus.ACTIVE, "Collecting vendor requirements.", "procurement");
        person(ws, copperline, owner, "Diego", "Morales", "diego.morales@copperline.example", "Head of Finance", "312-555-0130", "Outbound", RelationshipStatus.NEW, "Not yet in the thread.", "finance");
        person(ws, brightline, owner, "June", "Ellis", "june.ellis@brightlinehealth.example", "VP People", "303-555-0151", "Referral", RelationshipStatus.NEW, "Possible executive sponsor.", "evaluator");
        ProspectEntity chris = person(ws, kitefield, owner, "Chris", "Dalton", "chris.dalton@kitefield.example", "CEO", "415-555-0101", "Website", RelationshipStatus.NURTURING, "Passed on the enterprise plan.", "closed-lost");

        Map<String, PipelineStageEntity> stage = stages.findByWorkspaceIdOrderByPositionAsc(ws).stream()
                .collect(Collectors.toMap(PipelineStageEntity::getName, item -> item));

        OpportunityEntity northstarDeal = deal(ws, owner, northstar, stage.get("Qualified"), "Northstar platform rollout", 48000, 20, ago(4, 11), "Demo requested. Stage still says Qualified.", olivia, noah);
        OpportunityEntity harborDeal = deal(ws, owner, harbor, stage.get("Contacted"), "Harbor advisory workspace", 18000, 30, ago(10, 15), "Marcus asked to reconnect in two weeks.", marcus);
        OpportunityEntity brightlineDeal = deal(ws, owner, brightline, stage.get("Proposal"), "Brightline ops command center", 72000, 15, ago(3, 16), "Proposal is with Priya and Elena.", priya, elena);
        deal(ws, owner, kitefield, stage.get("Qualified"), "Kitefield team plan", 12000, 40, ago(5, 13), "Pilot scoped to one squad after launch.", jonah, samira);
        OpportunityEntity copperDeal = deal(ws, owner, copperline, stage.get("New Lead"), "Copperline logistics pilot", 36000, 45, ago(18, 10), "No reply to the intro.", caleb, hannah);
        deal(ws, owner, vellum, stage.get("Contacted"), "Vellum studio seats", 9600, 25, ago(1, 17), "Leo paused the tools review.", leo);
        OpportunityEntity atlasDeal = deal(ws, owner, atlas, stage.get("Negotiation"), "Atlas regional rollout", 54000, 18, ago(18, 9), "Waiting on procurement notes.", andre, aisha);
        OpportunityEntity sableDeal = deal(ws, owner, sable, stage.get("Negotiation"), "Sable finance workspace", 41000, 12, ago(2, 14), "Legal redlines on the DPA.", nina);
        deal(ws, owner, juniper, stage.get("Qualified"), "Juniper district pilot", 22000, 35, ago(5, 12), "Demo timing is still vague.", maya);
        OpportunityEntity redwoodDeal = deal(ws, owner, redwood, stage.get("Meeting Scheduled"), "Redwood partnerships desk", 27500, 21, ago(1, 15), "Thursday call is already on the calendar.", sarah, theo);
        deal(ws, owner, northstar, stage.get("New Lead"), "Northstar expansion seats", 15000, 50, ago(8, 10), "Noah asked about a second team.", noah);
        deal(ws, owner, brightline, stage.get("Contacted"), "Brightline security add-on", 8400, 28, ago(4, 9), "Elena wants a security questionnaire.", elena);
        deal(ws, owner, atlas, stage.get("Proposal"), "Atlas procurement track", 19000, 22, ago(8, 11), "Aisha is comparing vendors.", aisha);
        deal(ws, owner, harbor, stage.get("Closed Won"), "Harbor second team", 6000, -5, ago(20, 16), "Riley's team is live.", riley);
        deal(ws, owner, kitefield, stage.get("Closed Lost"), "Kitefield enterprise", 30000, -12, ago(25, 11), "Chris chose to wait until after launch.", chris, jonah);

        thread(ws, olivia, "Northstar demo",
                msg(EmailDirection.OUTBOUND, "Alex Rivera", AuthService.DEMO_EMAIL, olivia.getEmail(), ago(10, 9),
                        "Hi Olivia — I run Lumenpath. We help founder-led teams keep the pipeline current without the usual CRM upkeep. Worth a short look?"),
                msg(EmailDirection.INBOUND, "Olivia Chen", olivia.getEmail(), AuthService.DEMO_EMAIL, ago(8, 14),
                        "Thanks Alex — we're evaluating tools for the ops team. What does onboarding look like?"),
                msg(EmailDirection.OUTBOUND, "Alex Rivera", AuthService.DEMO_EMAIL, olivia.getEmail(), ago(7, 10),
                        "Onboarding is a guided workspace setup, usually a week for a team your size. I can show the briefing and pipeline on a short demo."),
                msg(EmailDirection.INBOUND, "Olivia Chen", olivia.getEmail(), AuthService.DEMO_EMAIL, ago(4, 11),
                        "Sounds good. Can we schedule a demo next Thursday?"));
        thread(ws, marcus, "Harbor planning cycle",
                msg(EmailDirection.OUTBOUND, "Alex Rivera", AuthService.DEMO_EMAIL, marcus.getEmail(), ago(20, 10),
                        "Marcus — following up after the Boston conversation. Happy to keep this light while the partners plan."),
                msg(EmailDirection.INBOUND, "Marcus Hale", marcus.getEmail(), AuthService.DEMO_EMAIL, ago(16, 15),
                        "Useful context. I need a week with the other partners before I can say more."),
                msg(EmailDirection.INBOUND, "Marcus Hale", marcus.getEmail(), AuthService.DEMO_EMAIL, ago(14, 9),
                        "This is useful, but our partners are in a planning cycle. Let's reconnect in two weeks."));
        thread(ws, priya, "Brightline proposal",
                msg(EmailDirection.INBOUND, "Priya Shah", priya.getEmail(), AuthService.DEMO_EMAIL, ago(12, 11),
                        "Can you send pricing for 40 seats and implementation?"),
                msg(EmailDirection.OUTBOUND, "Alex Rivera", AuthService.DEMO_EMAIL, priya.getEmail(), ago(11, 16),
                        "Attached the proposal for 40 seats plus a one-week onboarding. Elena is copied on the security section."),
                msg(EmailDirection.INBOUND, "Priya Shah", priya.getEmail(), AuthService.DEMO_EMAIL, ago(6, 13),
                        "Received. I'm walking Elena through the implementation section."),
                msg(EmailDirection.INBOUND, "Priya Shah", priya.getEmail(), AuthService.DEMO_EMAIL, ago(3, 16),
                        "The proposal looks right. I need to review it with Elena before Friday."));
        thread(ws, jonah, "Kitefield timing",
                msg(EmailDirection.OUTBOUND, "Alex Rivera", AuthService.DEMO_EMAIL, jonah.getEmail(), ago(9, 10),
                        "Jonah — a one-squad pilot is enough if a full rollout is early."),
                msg(EmailDirection.INBOUND, "Jonah Brooks", jonah.getEmail(), AuthService.DEMO_EMAIL, ago(6, 18),
                        "We're interested, but I'm not sure we need this until after our launch."),
                msg(EmailDirection.OUTBOUND, "Alex Rivera", AuthService.DEMO_EMAIL, jonah.getEmail(), ago(5, 9),
                        "Understood. I can keep the pilot scoped to one squad and wait for your launch date."));
        thread(ws, nina, "Sable legal review",
                msg(EmailDirection.OUTBOUND, "Alex Rivera", AuthService.DEMO_EMAIL, nina.getEmail(), ago(9, 11),
                        "Nina — sending the data processing terms with the order form."),
                msg(EmailDirection.INBOUND, "Nina Kapoor", nina.getEmail(), AuthService.DEMO_EMAIL, ago(4, 15),
                        "Finance is fine with the seat price. Legal still needs to read the DPA."),
                msg(EmailDirection.INBOUND, "Nina Kapoor", nina.getEmail(), AuthService.DEMO_EMAIL, ago(2, 10),
                        "Legal has two redlines on the data processing terms. If we clear those, we can target a start next month."),
                msg(EmailDirection.OUTBOUND, "Alex Rivera", AuthService.DEMO_EMAIL, nina.getEmail(), ago(2, 14),
                        "I'll send revised terms today."));
        thread(ws, sarah, "Redwood briefing",
                msg(EmailDirection.OUTBOUND, "Alex Rivera", AuthService.DEMO_EMAIL, sarah.getEmail(), ago(9, 9),
                        "Sarah — the short version is a morning briefing that only uses CRM mail tied to prospects."),
                msg(EmailDirection.INBOUND, "Sarah Lin", sarah.getEmail(), AuthService.DEMO_EMAIL, ago(7, 13),
                        "I like the briefing concept. Can you summarize how the assistant uses email without pulling in personal mail?"),
                msg(EmailDirection.OUTBOUND, "Alex Rivera", AuthService.DEMO_EMAIL, sarah.getEmail(), ago(6, 11),
                        "It only syncs messages that match prospect addresses in the workspace. Personal mail stays out."),
                msg(EmailDirection.INBOUND, "Sarah Lin", sarah.getEmail(), AuthService.DEMO_EMAIL, ago(1, 15),
                        "Helpful. I'll share this with Theo before our Thursday call."));
        thread(ws, andre, "Atlas procurement",
                msg(EmailDirection.OUTBOUND, "Alex Rivera", AuthService.DEMO_EMAIL, andre.getEmail(), ago(21, 10),
                        "Andre — thanks again for the intro call. I wrote up the regional rollout sketch."),
                msg(EmailDirection.INBOUND, "Andre Wilson", andre.getEmail(), AuthService.DEMO_EMAIL, ago(18, 14),
                        "Looping Aisha from procurement. She'll send the vendor questions."),
                msg(EmailDirection.OUTBOUND, "Alex Rivera", AuthService.DEMO_EMAIL, andre.getEmail(), ago(18, 16),
                        "Thanks. I'll watch for Aisha's note."));
        thread(ws, caleb, "Copperline intro",
                msg(EmailDirection.OUTBOUND, "Alex Rivera", AuthService.DEMO_EMAIL, caleb.getEmail(), ago(16, 9),
                        "Caleb — we help ops teams see which deals actually moved this week. Open to a 20-minute look?"),
                msg(EmailDirection.OUTBOUND, "Alex Rivera", AuthService.DEMO_EMAIL, caleb.getEmail(), ago(9, 9),
                        "Bumping this once in case it landed under a freight tender."));
        thread(ws, maya, "Juniper district demo",
                msg(EmailDirection.OUTBOUND, "Alex Rivera", AuthService.DEMO_EMAIL, maya.getEmail(), ago(11, 10),
                        "Maya — I can walk the district team through a pilot workspace whenever the calendar allows."),
                msg(EmailDirection.INBOUND, "Maya Okonkwo", maya.getEmail(), AuthService.DEMO_EMAIL, ago(5, 12),
                        "Can we see a demo with the district team sometime in early December?"),
                msg(EmailDirection.OUTBOUND, "Alex Rivera", AuthService.DEMO_EMAIL, maya.getEmail(), ago(5, 16),
                        "Yes. Tell me which week is real and I'll hold it."));
        thread(ws, leo, "Vellum tools review",
                msg(EmailDirection.OUTBOUND, "Alex Rivera", AuthService.DEMO_EMAIL, leo.getEmail(), ago(4, 11),
                        "Leo — sending the one-pager you asked for. No follow-up sequence attached."),
                msg(EmailDirection.INBOUND, "Leo Park", leo.getEmail(), AuthService.DEMO_EMAIL, ago(1, 17),
                        "Thanks, the one-pager is enough for now. I'll come back if we open a tools review."));

        activity(ws, owner, olivia, northstarDeal, ActivityType.CALL, "Intro call with Olivia", "Talked through the ops briefing. She asked for a demo.", ago(9, 15));
        activity(ws, owner, priya, brightlineDeal, ActivityType.NOTE, "Proposal sent to Priya", "40 seats plus onboarding. Waiting on Elena.", ago(11, 16));
        activity(ws, owner, sarah, redwoodDeal, ActivityType.MEETING, "Working session notes", "Sarah wants the assistant limited to prospect mail.", ago(6, 15));
        activity(ws, owner, nina, sableDeal, ActivityType.NOTE, "Legal redlines received", "Two DPA comments. Revised terms promised the same day.", ago(2, 14));
        activity(ws, owner, jonah, null, ActivityType.CALL, "Call with Jonah", "Interest is real, timing is after launch.", ago(6, 18));
        activity(ws, owner, maya, null, ActivityType.NOTE, "District demo requested", "Date is early December and not specific.", ago(5, 12));
        activity(ws, owner, riley, null, ActivityType.EMAIL, "Harbor team went live", "Riley confirmed the second team is using the workspace.", ago(20, 16));
        activity(ws, owner, chris, null, ActivityType.NOTE, "Enterprise plan declined", "Chris will not buy the larger plan before launch.", ago(25, 11));
        activity(ws, owner, andre, atlasDeal, ActivityType.CALL, "Atlas intro call", "Andre will bring procurement in.", ago(21, 11));
        activity(ws, owner, leo, null, ActivityType.NOTE, "Vellum asked to pause", "Do not start a follow-up sequence.", ago(1, 17));
        activity(ws, owner, olivia, northstarDeal, ActivityType.TASK, "Sent Northstar case study", "Olivia had asked how other ops teams onboard.", ago(6, 10));
        activity(ws, owner, elena, null, ActivityType.NOTE, "Security questions outstanding", "Elena still needs the questionnaire.", ago(4, 9));
        activity(ws, owner, aisha, null, ActivityType.NOTE, "Procurement checklist", "Aisha is comparing three vendors.", ago(8, 11));
        activity(ws, owner, theo, redwoodDeal, ActivityType.CALL, "Prep call with Theo", "He will join Sarah on Thursday.", ago(7, 16));
        activity(ws, owner, null, brightlineDeal, ActivityType.STAGE_CHANGE, "Moved Brightline to Proposal", "Pricing request from Priya.", ago(12, 12));

        task(ws, owner, "Send revised DPA to Nina Kapoor", "Two redlines from Sable legal.", at(1, 16), nina, sableDeal, false, null);
        task(ws, owner, "Prepare demo agenda for Sarah Lin", "Thursday call with Theo.", at(2, 9), sarah, redwoodDeal, false, null);
        task(ws, owner, "Follow up with Caleb Ortiz", "Intro has had no reply.", ago(3, 9), caleb, copperDeal, false, null);
        task(ws, owner, "Review Brightline proposal comments", "Priya is reviewing with Elena before Friday.", at(0, 17), priya, brightlineDeal, false, null);
        task(ws, owner, "Send a short intro to June Ellis", "Possible executive sponsor at Brightline.", at(5, 10), null, brightlineDeal, false, null);
        task(ws, owner, "Send Northstar case study", "Completed after Olivia asked about onboarding.", ago(1, 11), olivia, northstarDeal, true, ago(1, 11));
        task(ws, owner, "Book Harbor intro", "Original intro with Marcus.", ago(20, 15), marcus, harborDeal, true, ago(20, 15));
        task(ws, owner, "Ask Elena for the security questionnaire", "Needed before the Brightline add-on.", at(3, 11), elena, null, false, null);
        task(ws, owner, "Update Atlas pipeline notes", "Procurement has been quiet.", ago(1, 10), andre, atlasDeal, false, null);
        task(ws, owner, "Send Juniper a one-page pilot outline", "Maya has not picked a date.", at(4, 10), maya, null, false, null);

        meeting(ws, "Northstar demo with Olivia Chen", "Show the briefing and move the deal only if she confirms Thursday.", at(1, 10), 30, olivia, northstarDeal);
        meeting(ws, "Redwood Thursday call with Sarah Lin", "Theo is joining. Cover how mail is scoped to prospects.", at(2, 14), 45, sarah, redwoodDeal);
        meeting(ws, "Brightline proposal review", "Priya and Elena. Bring the implementation timeline.", at(3, 11), 45, priya, brightlineDeal);
        meeting(ws, "Atlas ops sync", "Andre asked for a check-in. Confirm whether Aisha can attend.", at(5, 15), 30, andre, atlasDeal);
        meeting(ws, "Sable legal check-in", "Walk Nina through the revised DPA.", at(6, 9), 30, nina, sableDeal);

        EmailConnectionEntity mailbox = new EmailConnectionEntity();
        mailbox.setWorkspaceId(ws);
        mailbox.setUserId(owner);
        mailbox.setProvider(ProviderType.MOCK);
        mailbox.setAccountEmail(AuthService.DEMO_EMAIL);
        mailbox.setStatus(ConnectionStatus.CONNECTED);
        mailbox.setScopes("demo");
        emailConnections.save(mailbox);

        CalendarConnectionEntity calendar = new CalendarConnectionEntity();
        calendar.setWorkspaceId(ws);
        calendar.setUserId(owner);
        calendar.setProvider(ProviderType.MOCK);
        calendar.setAccountEmail(AuthService.DEMO_EMAIL);
        calendar.setStatus(ConnectionStatus.CONNECTED);
        calendar.setScopes("demo");
        calendarConnections.save(calendar);

        sync(ws, "GMAIL", "DEMO", "Demo mailbox is ready. Connect Gmail when you want a real account.");
        sync(ws, "GOOGLE_CALENDAR", "DEMO", "Demo calendar is ready. Connect Google Calendar when you want a real calendar.");

        recommendations.generateForWorkspace(ws, owner);
    }

    private void sync(UUID workspaceId, String provider, String status, String message) {
        SyncStateEntity state = new SyncStateEntity();
        state.setWorkspaceId(workspaceId);
        state.setProvider(provider);
        state.setStatus(status);
        state.setMessage(message);
        state.setLastSyncedAt(Instant.now());
        syncStates.save(state);
    }

    private CompanyEntity company(UUID workspaceId, String name, String industry, String website, String location) {
        CompanyEntity company = new CompanyEntity();
        company.setWorkspaceId(workspaceId);
        company.setName(name);
        company.setIndustry(industry);
        company.setWebsite(website);
        company.setLocation(location);
        return companies.save(company);
    }

    private ProspectEntity person(UUID workspaceId, CompanyEntity company, UUID ownerId, String first, String last, String email,
                                  String title, String phone, String source, RelationshipStatus status, String notes, String tag) {
        ProspectEntity prospect = new ProspectEntity();
        prospect.setWorkspaceId(workspaceId);
        prospect.setCompany(company);
        prospect.setOwnerId(ownerId);
        prospect.setFirstName(first);
        prospect.setLastName(last);
        prospect.setEmail(email);
        prospect.setPhone(phone);
        prospect.setJobTitle(title);
        prospect.setIndustry(company.getIndustry());
        prospect.setWebsite(company.getWebsite());
        prospect.setLocation(company.getLocation());
        prospect.setLeadSource(source);
        prospect.setRelationshipStatus(status);
        prospect.setNotes(notes);
        prospect.setArchived(false);
        prospect.getTags().add(tag);
        prospect.setCreatedAt(ago(40, 9));
        return prospects.save(prospect);
    }

    private OpportunityEntity deal(UUID workspaceId, UUID ownerId, CompanyEntity company, PipelineStageEntity stage, String name,
                                   long dollars, int closeInDays, Instant lastActivity, String description, ProspectEntity... people) {
        OpportunityEntity opportunity = new OpportunityEntity();
        opportunity.setWorkspaceId(workspaceId);
        opportunity.setOwnerId(ownerId);
        opportunity.setCompany(company);
        opportunity.setStage(stage);
        opportunity.setName(name);
        opportunity.setValueCents(dollars * 100);
        opportunity.setExpectedCloseDate(LocalDate.now().plusDays(closeInDays));
        opportunity.setProbability(stage.getProbability());
        opportunity.setDescription(description);
        opportunity.setLastActivityAt(lastActivity);
        opportunity.setCreatedAt(lastActivity.minus(12, ChronoUnit.DAYS));
        for (ProspectEntity person : people) {
            if (person != null) {
                opportunity.getProspects().add(person);
            }
        }
        return opportunities.save(opportunity);
    }

    private void thread(UUID workspaceId, ProspectEntity prospect, String subject, SeedMessage... parts) {
        EmailThreadEntity thread = new EmailThreadEntity();
        thread.setWorkspaceId(workspaceId);
        thread.setProspectId(prospect.getId());
        thread.setProvider(ProviderType.MOCK);
        thread.setProviderThreadId("demo-" + prospect.getId());
        thread.setSubject(subject);
        thread.setUnanswered(false);
        threads.save(thread);
        SeedMessage last = parts[parts.length - 1];
        for (int i = 0; i < parts.length; i++) {
            SeedMessage part = parts[i];
            EmailMessageEntity message = new EmailMessageEntity();
            message.setThreadId(thread.getId());
            message.setWorkspaceId(workspaceId);
            message.setProviderMessageId(thread.getProviderThreadId() + "-" + i);
            message.setFromEmail(part.fromEmail());
            message.setFromName(part.fromName());
            message.setToEmails(part.toEmail());
            message.setDirection(part.direction());
            message.setSubject(subject);
            message.setBodyText(part.body());
            message.setDeliveryState(part.direction() == EmailDirection.INBOUND ? DeliveryState.RECEIVED : DeliveryState.SENT);
            message.setSentAt(part.sentAt());
            messages.save(message);
        }
        thread.setLastMessageAt(last.sentAt());
        thread.setSnippet(last.body().length() > 160 ? last.body().substring(0, 157) + "…" : last.body());
        thread.setUnanswered(last.direction() == EmailDirection.OUTBOUND);
        if (prospect.getLastActivityAt() == null || last.sentAt().isAfter(prospect.getLastActivityAt())) {
            prospect.setLastActivityAt(last.sentAt());
            prospect.setLastContactedAt(last.sentAt());
        }
    }

    private void activity(UUID workspaceId, UUID actorId, ProspectEntity prospect, OpportunityEntity opportunity, ActivityType type,
                          String title, String body, Instant when) {
        ActivityEntity activity = new ActivityEntity();
        activity.setWorkspaceId(workspaceId);
        activity.setActorId(actorId);
        activity.setProspectId(prospect == null ? null : prospect.getId());
        activity.setOpportunityId(opportunity == null ? null : opportunity.getId());
        activity.setType(type);
        activity.setTitle(title);
        activity.setBody(body);
        activity.setOccurredAt(when);
        activity.setCreatedAt(when);
        activities.save(activity);
    }

    private void task(UUID workspaceId, UUID ownerId, String title, String notes, Instant due, ProspectEntity prospect,
                      OpportunityEntity opportunity, boolean completed, Instant completedAt) {
        TaskEntity task = new TaskEntity();
        task.setWorkspaceId(workspaceId);
        task.setOwnerId(ownerId);
        task.setTitle(title);
        task.setNotes(notes);
        task.setDueAt(due);
        task.setProspectId(prospect == null ? null : prospect.getId());
        task.setOpportunityId(opportunity == null ? null : opportunity.getId());
        task.setStatus(completed ? TaskStatus.COMPLETED : TaskStatus.OPEN);
        task.setSource(TaskSource.MANUAL);
        task.setCompletedAt(completedAt);
        tasks.save(task);
    }

    private void meeting(UUID workspaceId, String title, String description, Instant start, int minutes, ProspectEntity prospect, OpportunityEntity opportunity) {
        CalendarEventEntity event = new CalendarEventEntity();
        event.setWorkspaceId(workspaceId);
        event.setTitle(title);
        event.setDescription(description);
        event.setLocation("Video call");
        event.setStartsAt(start);
        event.setEndsAt(start.plus(minutes, ChronoUnit.MINUTES));
        event.setProspectId(prospect == null ? null : prospect.getId());
        event.setOpportunityId(opportunity == null ? null : opportunity.getId());
        event.setProvider(ProviderType.MOCK);
        event.setExternalSync(false);
        events.save(event);
    }

    private SeedMessage msg(EmailDirection direction, String fromName, String fromEmail, String toEmail, Instant sentAt, String body) {
        return new SeedMessage(direction, fromName, fromEmail, toEmail, sentAt, body);
    }

    private Instant ago(int days, int hour) {
        return ZonedDateTime.now(ZONE).minusDays(days).withHour(hour).withMinute(0).withSecond(0).withNano(0).toInstant();
    }

    private Instant at(int daysFromNow, int hour) {
        return ZonedDateTime.now(ZONE).plusDays(daysFromNow).withHour(hour).withMinute(0).withSecond(0).withNano(0).toInstant();
    }

    private record SeedMessage(EmailDirection direction, String fromName, String fromEmail, String toEmail, Instant sentAt, String body) {
    }
}
