package com.foundercrm.company;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CompanyRepository extends JpaRepository<CompanyEntity, UUID> {

    List<CompanyEntity> findByWorkspaceIdOrderByNameAsc(UUID workspaceId);

    Optional<CompanyEntity> findByIdAndWorkspaceId(UUID id, UUID workspaceId);

    Optional<CompanyEntity> findByWorkspaceIdAndNameIgnoreCase(UUID workspaceId, String name);
}
