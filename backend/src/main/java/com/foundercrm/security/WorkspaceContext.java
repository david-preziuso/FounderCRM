package com.foundercrm.security;

import com.foundercrm.domain.MembershipRole;

import java.util.UUID;

public record WorkspaceContext(UUID workspaceId, UUID userId, MembershipRole role) {
}
