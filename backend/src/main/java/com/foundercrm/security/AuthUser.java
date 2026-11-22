package com.foundercrm.security;

import java.util.UUID;

public record AuthUser(UUID id, String email, String fullName) {
}
