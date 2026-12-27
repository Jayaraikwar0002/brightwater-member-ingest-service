package com.brightwater.repository;

import com.brightwater.entity.SourceRecord;
import org.springframework.data.repository.Repository;

import java.util.List;
import java.util.UUID;

public interface RejectRepository extends Repository<SourceRecord, UUID> {
    List<SourceRecord> findTop100ByTenantIdAndStatus(UUID tenantId, String status);
}
