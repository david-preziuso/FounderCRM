package com.foundercrm.auth;

import com.foundercrm.workspace.WorkspaceDtos;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

public final class AuthDtos {

    private AuthDtos() {
    }

    public record RegisterRequest(
            @NotBlank @Email @Size(max = 255) String email,
            @NotBlank @Size(min = 8, max = 100) String password,
            @NotBlank @Size(max = 255) String fullName,
            @NotBlank @Size(max = 255) String workspaceName
    ) {
    }

    public record LoginRequest(
            @NotBlank @Email String email,
            @NotBlank String password
    ) {
    }

    public record UpdateProfileRequest(
            @NotBlank @Size(max = 255) String fullName,
            @Size(min = 8, max = 100) String password
    ) {
    }

    public record MeResponse(UUID id, String email, String fullName, List<WorkspaceDtos.WorkspaceView> workspaces) {
    }
}
