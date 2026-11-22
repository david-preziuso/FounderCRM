package com.foundercrm.email;

import com.foundercrm.domain.ProviderType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface EmailConnectionRepository extends JpaRepository<EmailConnectionEntity, UUID> {

    List<EmailConnectionEntity> findByWorkspaceId(UUID workspaceId);

    Optional<EmailConnectionEntity> findByWorkspaceIdAndProvider(UUID workspaceId, ProviderType provider);
}
