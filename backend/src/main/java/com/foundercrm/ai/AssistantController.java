package com.foundercrm.ai;

import com.foundercrm.security.WorkspaceContext;
import jakarta.validation.constraints.NotBlank;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api")
public class AssistantController {

    private final AssistantService assistant;

    public AssistantController(AssistantService assistant) {
        this.assistant = assistant;
    }

    @GetMapping("/assistant/conversations")
    public List<AssistantService.ConversationSummary> list(WorkspaceContext context) {
        return assistant.list(context);
    }

    @GetMapping("/assistant/conversations/{id}")
    public List<AssistantService.ChatMessage> history(WorkspaceContext context, @PathVariable UUID id) {
        return assistant.history(context, id);
    }

    @PostMapping("/assistant/chat")
    public AssistantService.ChatResponse chat(WorkspaceContext context, @RequestBody ChatRequest request) {
        return assistant.chat(context, request.conversationId(), request.message());
    }

    @GetMapping("/prospects/{id}/insight")
    public AssistantService.InsightView insight(WorkspaceContext context, @PathVariable UUID id) {
        return assistant.insight(context, id);
    }

    public record ChatRequest(UUID conversationId, @NotBlank String message) {
    }
}
