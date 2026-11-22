package com.foundercrm.prospect;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProspectRepository extends JpaRepository<ProspectEntity, UUID>, JpaSpecificationExecutor<ProspectEntity> {

    Optional<ProspectEntity> findByIdAndWorkspaceId(UUID id, UUID workspaceId);

    List<ProspectEntity> findByWorkspaceIdAndArchivedFalse(UUID workspaceId);

    long countByWorkspaceIdAndArchivedFalse(UUID workspaceId);

    List<ProspectEntity> findByWorkspaceIdAndEmailIgnoreCase(UUID workspaceId, String email);
}
