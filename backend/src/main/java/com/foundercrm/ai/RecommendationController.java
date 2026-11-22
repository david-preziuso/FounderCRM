package com.foundercrm.ai;

import com.foundercrm.security.WorkspaceContext;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/recommendations")
public class RecommendationController {

    private final RecommendationService recommendations;

    public RecommendationController(RecommendationService recommendations) {
        this.recommendations = recommendations;
    }

    @GetMapping
    public List<RecommendationDtos.RecommendationResponse> list(WorkspaceContext context,
                                                                @RequestParam(required = false) String status) {
        return recommendations.list(context, status);
    }

    @GetMapping("/prospect/{prospectId}")
    public List<RecommendationDtos.RecommendationResponse> forProspect(WorkspaceContext context, @PathVariable UUID prospectId) {
        return recommendations.pendingForProspect(context.workspaceId(), prospectId);
    }

    @PostMapping("/generate")
    public RecommendationDtos.GenerateResult generate(WorkspaceContext context) {
        return recommendations.generate(context);
    }

    @PostMapping("/{id}/accept")
    public RecommendationDtos.RecommendationResponse accept(WorkspaceContext context, @PathVariable UUID id,
                                                            @RequestBody(required = false) RecommendationDtos.DecisionRequest request) {
        return recommendations.accept(context, id, request == null ? null : request.dueAt());
    }

    @PostMapping("/{id}/dismiss")
    public RecommendationDtos.RecommendationResponse dismiss(WorkspaceContext context, @PathVariable UUID id) {
        return recommendations.dismiss(context, id);
    }

    @PostMapping("/{id}/complete")
    public RecommendationDtos.RecommendationResponse complete(WorkspaceContext context, @PathVariable UUID id) {
        return recommendations.complete(context, id);
    }
}
