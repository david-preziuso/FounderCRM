package com.foundercrm.opportunity;

import com.foundercrm.security.WorkspaceContext;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api")
public class OpportunityController {

    private final OpportunityService opportunities;

    public OpportunityController(OpportunityService opportunities) {
        this.opportunities = opportunities;
    }

    @GetMapping("/pipeline")
    public OpportunityDtos.PipelineResponse board(WorkspaceContext context,
                                                  @RequestParam(required = false) String q,
                                                  @RequestParam(required = false) UUID ownerId) {
        return opportunities.board(context, q, ownerId);
    }

    @GetMapping("/opportunities/{id}")
    public OpportunityDtos.OpportunityResponse get(WorkspaceContext context, @PathVariable UUID id) {
        return opportunities.get(context, id);
    }

    @PostMapping("/opportunities")
    @ResponseStatus(HttpStatus.CREATED)
    public OpportunityDtos.OpportunityResponse create(WorkspaceContext context,
                                                      @Valid @RequestBody OpportunityDtos.SaveOpportunityRequest request) {
        return opportunities.create(context, request);
    }

    @PutMapping("/opportunities/{id}")
    public OpportunityDtos.OpportunityResponse update(WorkspaceContext context, @PathVariable UUID id,
                                                      @Valid @RequestBody OpportunityDtos.SaveOpportunityRequest request) {
        return opportunities.update(context, id, request);
    }

    @PatchMapping("/opportunities/{id}/stage")
    public OpportunityDtos.OpportunityResponse changeStage(WorkspaceContext context, @PathVariable UUID id,
                                                           @Valid @RequestBody OpportunityDtos.StageChangeRequest request) {
        return opportunities.changeStage(context, id, request.stageId());
    }

    @DeleteMapping("/opportunities/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(WorkspaceContext context, @PathVariable UUID id) {
        opportunities.delete(context, id);
    }
}
