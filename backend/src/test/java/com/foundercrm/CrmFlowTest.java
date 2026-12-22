package com.foundercrm;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.foundercrm.domain.ConnectionStatus;
import com.foundercrm.domain.EmailDirection;
import com.foundercrm.domain.ProviderType;
import com.foundercrm.email.EmailConnectionEntity;
import com.foundercrm.email.EmailConnectionRepository;
import com.foundercrm.email.EmailMessageEntity;
import com.foundercrm.email.EmailMessageRepository;
import com.foundercrm.email.EmailThreadEntity;
import com.foundercrm.email.EmailThreadRepository;
import com.foundercrm.email.RemoteMailbox;
import com.foundercrm.integration.GoogleTokenService;
import com.foundercrm.integration.IntegrationException;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CrmFlowTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    ObjectMapper json;

    @Autowired
    EmailThreadRepository threads;

    @Autowired
    EmailMessageRepository messages;

    @Autowired
    EmailConnectionRepository connections;

    @Autowired
    GoogleTokenService tokens;

    @MockitoBean
    RemoteMailbox mailbox;

    @Test
    void demoWorkflowPersistsAcrossModulesAndStaysInsideTheWorkspace() throws Exception {
        mvc.perform(get("/api/prospects")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/login")
                        .header("X-FounderCRM", "1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"nobody@example.com\",\"password\":\"password1\"}"))
                .andExpect(status().isUnauthorized());

        String suffix = UUID.randomUUID().toString().substring(0, 8);
        Session owner = register("ada-" + suffix + "@example.com", "Ada Founder", "Ada Co");
        Session outsider = register("bea-" + suffix + "@example.com", "Bea Other", "Bea Co");

        mvc.perform(post("/api/prospects")
                        .cookie(owner.cookie())
                        .header("X-Workspace-Id", owner.workspaceId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(prospectBody("Olivia", "Chen", "olivia-" + suffix + "@northstar.test")))
                .andExpect(status().isForbidden());

        JsonNode created = body(mvc.perform(post("/api/prospects")
                        .cookie(owner.cookie())
                        .header("X-FounderCRM", "1")
                        .header("X-Workspace-Id", owner.workspaceId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(prospectBody("Olivia", "Chen", "olivia-" + suffix + "@northstar.test")))
                .andExpect(status().isCreated())
                .andReturn());
        String prospectId = created.get("id").asText();

        mvc.perform(put("/api/prospects/" + prospectId)
                        .cookie(owner.cookie())
                        .header("X-FounderCRM", "1")
                        .header("X-Workspace-Id", owner.workspaceId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(prospectBody("Olivia", "Chen-West", "olivia-" + suffix + "@northstar.test")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lastName").value("Chen-West"));

        mvc.perform(post("/api/prospects")
                        .cookie(owner.cookie())
                        .header("X-FounderCRM", "1")
                        .header("X-Workspace-Id", owner.workspaceId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(prospectBody("Olivia", "Duplicate", "olivia-" + suffix + "@northstar.test")))
                .andExpect(status().isCreated());
        mvc.perform(get("/api/prospects/duplicates")
                        .cookie(owner.cookie())
                        .header("X-Workspace-Id", owner.workspaceId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].prospects.length()").value(2));

        mvc.perform(get("/api/prospects/" + prospectId)
                        .cookie(outsider.cookie())
                        .header("X-Workspace-Id", outsider.workspaceId()))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/prospects/" + prospectId)
                        .cookie(outsider.cookie())
                        .header("X-Workspace-Id", owner.workspaceId()))
                .andExpect(status().isForbidden());

        JsonNode pipeline = body(mvc.perform(get("/api/pipeline")
                        .cookie(owner.cookie())
                        .header("X-Workspace-Id", owner.workspaceId()))
                .andExpect(status().isOk())
                .andReturn());
        String newLead = stageId(pipeline, "New Lead");
        String meeting = stageId(pipeline, "Meeting Scheduled");
        JsonNode deal = body(mvc.perform(post("/api/opportunities")
                        .cookie(owner.cookie())
                        .header("X-FounderCRM", "1")
                        .header("X-Workspace-Id", owner.workspaceId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Northstar rollout","stageId":"%s","prospectIds":["%s"],"valueCents":2500000,"expectedCloseDate":"%s","description":"Platform evaluation"}
                                """.formatted(newLead, prospectId, LocalDate.now().plusDays(30))))
                .andExpect(status().isCreated())
                .andReturn());
        String opportunityId = deal.get("id").asText();

        mvc.perform(patch("/api/opportunities/" + opportunityId + "/stage")
                        .cookie(owner.cookie())
                        .header("X-FounderCRM", "1")
                        .header("X-Workspace-Id", owner.workspaceId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"stageId\":\"" + meeting + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stageName").value("Meeting Scheduled"));

        String contacted = stageId(pipeline, "Contacted");
        mvc.perform(patch("/api/opportunities/" + opportunityId + "/stage")
                        .cookie(owner.cookie())
                        .header("X-FounderCRM", "1")
                        .header("X-Workspace-Id", owner.workspaceId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"stageId\":\"" + contacted + "\"}"))
                .andExpect(status().isOk());

        UUID threadId = storeInbound(UUID.fromString(owner.workspaceId()), UUID.fromString(prospectId),
                "Can we schedule a demo next Thursday?");
        mvc.perform(post("/api/recommendations/generate").cookie(owner.cookie())
                        .header("X-FounderCRM", "1").header("X-Workspace-Id", owner.workspaceId()))
                .andExpect(status().isOk());
        mvc.perform(get("/api/recommendations").cookie(owner.cookie())
                        .header("X-Workspace-Id", owner.workspaceId()).param("status", "PENDING"))
                .andExpect(jsonPath("$[?(@.type == 'STAGE_UPDATE')]").isEmpty())
                .andExpect(jsonPath("$[?(@.type == 'FOLLOW_UP')]").isNotEmpty());
        addReply(threadId, "Our demo is confirmed for next Thursday.");

        JsonNode recommendations = body(mvc.perform(post("/api/recommendations/generate")
                        .cookie(owner.cookie())
                        .header("X-FounderCRM", "1")
                        .header("X-Workspace-Id", owner.workspaceId()))
                .andExpect(status().isOk())
                .andReturn());
        assertTrue(recommendations.get("pending").asLong() >= 1);

        JsonNode pending = body(mvc.perform(get("/api/recommendations")
                        .cookie(owner.cookie())
                        .header("X-Workspace-Id", owner.workspaceId())
                        .param("status", "PENDING"))
                .andExpect(status().isOk())
                .andReturn());
        String recommendationId = null;
        for (JsonNode item : pending) {
            if ("STAGE_UPDATE".equals(item.get("type").asText()) && "Meeting Scheduled".equals(item.get("suggestedStageName").asText())) {
                recommendationId = item.get("id").asText();
                assertTrue(item.get("evidence").asText().toLowerCase().contains("demo is confirmed"));
            }
        }
        assertTrue(recommendationId != null, "expected a Meeting Scheduled recommendation");
        addReply(threadId, "Our demo is cancelled.");
        mvc.perform(post("/api/recommendations/" + recommendationId + "/accept")
                        .cookie(owner.cookie()).header("X-FounderCRM", "1").header("X-Workspace-Id", owner.workspaceId())
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isConflict());
        addReply(threadId, "Our demo is confirmed for Friday instead.");
        mvc.perform(post("/api/recommendations/generate").cookie(owner.cookie())
                        .header("X-FounderCRM", "1").header("X-Workspace-Id", owner.workspaceId()))
                .andExpect(status().isOk());
        JsonNode updated = body(mvc.perform(get("/api/recommendations").cookie(owner.cookie())
                        .header("X-Workspace-Id", owner.workspaceId()).param("status", "PENDING"))
                .andExpect(status().isOk()).andReturn());
        recommendationId = null;
        for (JsonNode item : updated) {
            if ("STAGE_UPDATE".equals(item.path("type").asText()) && item.path("evidence").asText().contains("Friday")) {
                recommendationId = item.get("id").asText();
            }
        }
        assertTrue(recommendationId != null, "new confirmation should produce a fresh recommendation");
        mvc.perform(post("/api/recommendations/" + recommendationId + "/accept")
                        .cookie(owner.cookie())
                        .header("X-FounderCRM", "1")
                        .header("X-Workspace-Id", owner.workspaceId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACCEPTED"));
        JsonNode after = body(mvc.perform(get("/api/pipeline")
                        .cookie(owner.cookie())
                        .header("X-Workspace-Id", owner.workspaceId()))
                .andReturn());
        assertEquals("Meeting Scheduled", stageOf(after, "Northstar rollout"));

        JsonNode task = body(mvc.perform(post("/api/tasks")
                        .cookie(owner.cookie())
                        .header("X-FounderCRM", "1")
                        .header("X-Workspace-Id", owner.workspaceId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Follow up with Olivia","prospectId":"%s","opportunityId":"%s","dueAt":"%s"}
                                """.formatted(prospectId, opportunityId, Instant.now().minus(1, ChronoUnit.DAYS))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.overdue").value(true))
                .andReturn());
        mvc.perform(get("/api/dashboard")
                        .cookie(owner.cookie())
                        .header("X-Workspace-Id", owner.workspaceId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.kpis.activeProspects").value(2))
                .andExpect(jsonPath("$.kpis.openOpportunities").value(1))
                .andExpect(jsonPath("$.kpis.pipelineValueCents").value(2500000))
                .andExpect(jsonPath("$.kpis.overdueFollowUps").value(1));
        mvc.perform(post("/api/tasks/" + task.get("id").asText() + "/complete")
                        .cookie(owner.cookie())
                        .header("X-FounderCRM", "1")
                        .header("X-Workspace-Id", owner.workspaceId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"));

        mvc.perform(post("/api/emails/sync")
                        .cookie(owner.cookie())
                        .header("X-FounderCRM", "1")
                        .header("X-Workspace-Id", owner.workspaceId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DEMO"));

        mvc.perform(post("/api/emails/send")
                        .cookie(owner.cookie())
                        .header("X-FounderCRM", "1")
                        .header("X-Workspace-Id", owner.workspaceId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"prospectId":"%s","subject":"Hello","body":"Following up.","confirm":true}
                                """.formatted(prospectId)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.error.code").value("SEND_UNAVAILABLE"));

        connectGmail(UUID.fromString(owner.workspaceId()), UUID.fromString(owner.userId()));
        when(mailbox.listProspectMail(anyString(), anyString())).thenReturn(List.of(
                new RemoteMailbox.RemoteMessage("msg-match", "thr-match", "olivia-" + suffix + "@northstar.test", "Olivia",
                        "ada@example.com", "Demo", "Can we schedule a demo?", Instant.now()),
                new RemoteMailbox.RemoteMessage("msg-other", "thr-other", "stranger@example.com", "Stranger",
                        "ada@example.com", "Personal", "Unrelated", Instant.now())
        )).thenThrow(new IntegrationException(401, true, "token rejected"));

        mvc.perform(post("/api/emails/sync")
                        .cookie(owner.cookie())
                        .header("X-FounderCRM", "1")
                        .header("X-Workspace-Id", owner.workspaceId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("OK"))
                .andExpect(jsonPath("$.message").value("Synced 1 new prospect message."));
        assertTrue(messages.findByWorkspaceIdAndProviderMessageId(UUID.fromString(owner.workspaceId()), "msg-match").isPresent());
        assertFalse(messages.findByWorkspaceIdAndProviderMessageId(UUID.fromString(owner.workspaceId()), "msg-other").isPresent());

        mvc.perform(post("/api/emails/sync")
                        .cookie(owner.cookie())
                        .header("X-FounderCRM", "1")
                        .header("X-Workspace-Id", owner.workspaceId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("EXPIRED"));
        assertEquals(ConnectionStatus.EXPIRED, connections.findByWorkspaceIdAndProvider(
                UUID.fromString(owner.workspaceId()), ProviderType.GMAIL).orElseThrow().getStatus());

        mvc.perform(delete("/api/prospects/" + prospectId)
                        .cookie(owner.cookie())
                        .header("X-FounderCRM", "1")
                        .header("X-Workspace-Id", owner.workspaceId()))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/prospects/" + prospectId)
                        .cookie(owner.cookie())
                        .header("X-Workspace-Id", owner.workspaceId()))
                .andExpect(status().isNotFound());
    }

    private Session register(String email, String name, String workspace) throws Exception {
        MvcResult result = mvc.perform(post("/api/auth/register")
                        .header("X-FounderCRM", "1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","password":"password1","fullName":"%s","workspaceName":"%s"}
                                """.formatted(email, name, workspace)))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode me = json.readTree(result.getResponse().getContentAsString());
        Cookie cookie = result.getResponse().getCookie("fcrm_session");
        return new Session(cookie, me.get("id").asText(), me.get("workspaces").get(0).get("id").asText());
    }

    private UUID storeInbound(UUID workspaceId, UUID prospectId, String body) {
        EmailThreadEntity thread = new EmailThreadEntity();
        thread.setWorkspaceId(workspaceId);
        thread.setProspectId(prospectId);
        thread.setProvider(ProviderType.MOCK);
        thread.setSubject("Northstar next step");
        thread.setLastMessageAt(Instant.now().minus(1, ChronoUnit.HOURS));
        thread.setUnanswered(false);
        threads.save(thread);
        EmailMessageEntity message = new EmailMessageEntity();
        message.setThreadId(thread.getId());
        message.setWorkspaceId(workspaceId);
        message.setFromEmail("olivia@northstar.test");
        message.setToEmails("ada@example.com");
        message.setDirection(EmailDirection.INBOUND);
        message.setSubject(thread.getSubject());
        message.setBodyText(body);
        message.setDeliveryState(com.foundercrm.domain.DeliveryState.RECEIVED);
        message.setSentAt(thread.getLastMessageAt());
        messages.save(message);
        return thread.getId();
    }

    private void addReply(UUID threadId, String body) {
        var last = messages.findByThreadIdOrderBySentAtAsc(threadId).getLast();
        var reply = new EmailMessageEntity();
        reply.setThreadId(threadId);
        reply.setWorkspaceId(last.getWorkspaceId());
        reply.setFromEmail(last.getFromEmail());
        reply.setToEmails(last.getToEmails());
        reply.setDirection(EmailDirection.INBOUND);
        reply.setSubject(last.getSubject());
        reply.setBodyText(body);
        reply.setDeliveryState(last.getDeliveryState());
        reply.setSentAt(last.getSentAt().plusSeconds(60));
        messages.save(reply);
    }

    private void connectGmail(UUID workspaceId, UUID userId) {
        EmailConnectionEntity connection = new EmailConnectionEntity();
        connection.setWorkspaceId(workspaceId);
        connection.setUserId(userId);
        connection.setProvider(ProviderType.GMAIL);
        connection.setAccountEmail("ada@example.com");
        connection.setStatus(ConnectionStatus.CONNECTED);
        connection.setScopes("https://www.googleapis.com/auth/gmail.readonly https://www.googleapis.com/auth/gmail.send");
        connection.setAccessTokenEnc(tokens.encrypt("access-token"));
        connection.setTokenExpiresAt(Instant.now().plus(1, ChronoUnit.HOURS));
        connections.save(connection);
    }

    private JsonNode body(MvcResult result) throws Exception {
        return json.readTree(result.getResponse().getContentAsString());
    }

    private static String stageId(JsonNode pipeline, String name) {
        for (JsonNode stage : pipeline.get("stages")) {
            if (name.equals(stage.get("name").asText())) {
                return stage.get("id").asText();
            }
        }
        throw new AssertionError("Missing stage " + name);
    }

    private static String stageOf(JsonNode pipeline, String opportunityName) {
        for (JsonNode stage : pipeline.get("stages")) {
            for (JsonNode opportunity : stage.get("opportunities")) {
                if (opportunityName.equals(opportunity.get("name").asText())) {
                    return stage.get("name").asText();
                }
            }
        }
        throw new AssertionError("Missing opportunity " + opportunityName);
    }

    private static String prospectBody(String first, String last, String email) {
        return """
                {"firstName":"%s","lastName":"%s","email":"%s","companyName":"Northstar Labs","jobTitle":"Founder","relationshipStatus":"ACTIVE","leadSource":"Inbound","tags":["priority"]}
                """.formatted(first, last, email);
    }

    private record Session(Cookie cookie, String userId, String workspaceId) {
    }
}
