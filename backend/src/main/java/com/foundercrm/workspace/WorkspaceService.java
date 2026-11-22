package com.foundercrm.workspace;

import com.foundercrm.auth.UserEntity;
import com.foundercrm.auth.UserRepository;
import com.foundercrm.common.ApiException;
import com.foundercrm.domain.ClosedState;
import com.foundercrm.domain.MembershipRole;
import com.foundercrm.opportunity.PipelineStageEntity;
import com.foundercrm.opportunity.PipelineStageRepository;
import com.foundercrm.security.AuthUser;
import com.foundercrm.security.WorkspaceContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class WorkspaceService {

    private static final List<StageSeed> DEFAULT_STAGES = List.of(
            new StageSeed("New Lead", 0, 10, ClosedState.OPEN),
            new StageSeed("Contacted", 1, 20, ClosedState.OPEN),
            new StageSeed("Qualified", 2, 40, ClosedState.OPEN),
            new StageSeed("Meeting Scheduled", 3, 60, ClosedState.OPEN),
            new StageSeed("Proposal", 4, 70, ClosedState.OPEN),
            new StageSeed("Negotiation", 5, 80, ClosedState.OPEN),
            new StageSeed("Closed Won", 6, 100, ClosedState.WON),
            new StageSeed("Closed Lost", 7, 0, ClosedState.LOST)
    );

    private final WorkspaceRepository workspaces;
    private final MembershipRepository memberships;
    private final PipelineStageRepository stages;
    private final UserRepository users;

    public WorkspaceService(WorkspaceRepository workspaces, MembershipRepository memberships,
                            PipelineStageRepository stages, UserRepository users) {
        this.workspaces = workspaces;
        this.memberships = memberships;
        this.stages = stages;
        this.users = users;
    }

    @Transactional
    public WorkspaceEntity createForOwner(UserEntity owner, String name) {
        WorkspaceEntity workspace = new WorkspaceEntity();
        workspace.setName(name.trim());
        workspace.setOwnerId(owner.getId());
        workspace.setOnboardingCompleted(false);
        workspaces.save(workspace);

        MembershipEntity membership = new MembershipEntity();
        membership.setWorkspaceId(workspace.getId());
        membership.setUserId(owner.getId());
        membership.setRole(MembershipRole.OWNER);
        memberships.save(membership);
        createDefaultStages(workspace.getId());
        return workspace;
    }

    @Transactional
    public void createDefaultStages(java.util.UUID workspaceId) {
        for (StageSeed seed : DEFAULT_STAGES) {
            PipelineStageEntity stage = new PipelineStageEntity();
            stage.setWorkspaceId(workspaceId);
            stage.setName(seed.name());
            stage.setPosition(seed.position());
            stage.setProbability(seed.probability());
            stage.setClosedState(seed.closedState());
            stages.save(stage);
        }
    }

    @Transactional(readOnly = true)
    public List<WorkspaceDtos.WorkspaceView> listFor(AuthUser user) {
        return memberships.findByUserIdOrderByCreatedAtAsc(user.id()).stream()
                .map(membership -> {
                    WorkspaceEntity workspace = workspaces.findById(membership.getWorkspaceId())
                            .orElseThrow(() -> ApiException.notFound("Workspace not found."));
                    return new WorkspaceDtos.WorkspaceView(
                            workspace.getId(),
                            workspace.getName(),
                            membership.getRole().name(),
                            workspace.isOnboardingCompleted());
                })
                .toList();
    }

    @Transactional
    public WorkspaceDtos.WorkspaceView create(AuthUser user, WorkspaceDtos.CreateWorkspaceRequest request) {
        UserEntity owner = users.findById(user.id()).orElseThrow(() -> ApiException.unauthorized("Sign in required."));
        WorkspaceEntity workspace = createForOwner(owner, request.name());
        return new WorkspaceDtos.WorkspaceView(workspace.getId(), workspace.getName(), MembershipRole.OWNER.name(), false);
    }

    @Transactional
    public WorkspaceDtos.WorkspaceView update(WorkspaceContext context, WorkspaceDtos.UpdateWorkspaceRequest request) {
        WorkspaceEntity workspace = workspaces.findById(context.workspaceId())
                .orElseThrow(() -> ApiException.notFound("Workspace not found."));
        workspace.setName(request.name().trim());
        if (request.onboardingCompleted() != null) {
            workspace.setOnboardingCompleted(request.onboardingCompleted());
        }
        return new WorkspaceDtos.WorkspaceView(
                workspace.getId(),
                workspace.getName(),
                context.role().name(),
                workspace.isOnboardingCompleted());
    }

    @Transactional(readOnly = true)
    public List<WorkspaceDtos.MemberView> members(WorkspaceContext context) {
        return memberships.findByWorkspaceId(context.workspaceId()).stream()
                .map(membership -> {
                    UserEntity user = users.findById(membership.getUserId()).orElse(null);
                    return new WorkspaceDtos.MemberView(
                            membership.getUserId(),
                            user == null ? "Unknown" : user.getFullName(),
                            user == null ? "" : user.getEmail(),
                            membership.getRole().name());
                })
                .toList();
    }

    private record StageSeed(String name, int position, int probability, ClosedState closedState) {
    }
}
