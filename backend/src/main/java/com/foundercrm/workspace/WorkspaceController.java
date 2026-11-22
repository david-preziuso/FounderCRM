package com.foundercrm.workspace;

import com.foundercrm.security.AuthUser;
import com.foundercrm.security.WorkspaceContext;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/workspaces")
public class WorkspaceController {

    private final WorkspaceService workspaces;

    public WorkspaceController(WorkspaceService workspaces) {
        this.workspaces = workspaces;
    }

    @GetMapping
    public List<WorkspaceDtos.WorkspaceView> list(@AuthenticationPrincipal AuthUser user) {
        return workspaces.listFor(user);
    }

    @PostMapping
    public WorkspaceDtos.WorkspaceView create(@AuthenticationPrincipal AuthUser user,
                                              @Valid @RequestBody WorkspaceDtos.CreateWorkspaceRequest request) {
        return workspaces.create(user, request);
    }

    @PutMapping("/current")
    public WorkspaceDtos.WorkspaceView update(WorkspaceContext context,
                                              @Valid @RequestBody WorkspaceDtos.UpdateWorkspaceRequest request) {
        return workspaces.update(context, request);
    }

    @GetMapping("/current/members")
    public List<WorkspaceDtos.MemberView> members(WorkspaceContext context) {
        return workspaces.members(context);
    }
}
