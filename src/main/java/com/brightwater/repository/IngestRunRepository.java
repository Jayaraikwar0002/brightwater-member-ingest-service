package com.brightwater.repository;

import com.brightwater.entity.IngestRun;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface IngestRunRepository extends JpaRepository<IngestRun, UUID> {
    List<IngestRun> findTop50ByTenantIdOrderByCreatedAtDesc(UUID tenantId);
}
