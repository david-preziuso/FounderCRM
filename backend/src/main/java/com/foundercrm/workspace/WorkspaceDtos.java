package com.foundercrm.workspace;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public final class WorkspaceDtos {

    private WorkspaceDtos() {
    }

    public record WorkspaceView(UUID id, String name, String role, boolean onboardingCompleted) {
    }

    public record MemberView(UUID userId, String fullName, String email, String role) {
    }

    public record CreateWorkspaceRequest(@NotBlank @Size(max = 255) String name) {
    }

    public record UpdateWorkspaceRequest(@NotBlank @Size(max = 255) String name, Boolean onboardingCompleted) {
    }
}
