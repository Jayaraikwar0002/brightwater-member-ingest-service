package com.brightwater.repository;


import com.brightwater.entity.SmsToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.UUID;

public interface SmsTokenRepository extends JpaRepository<SmsToken, UUID> {
    @Modifying
    @Query("update SmsToken t set t.memberId = :to where t.tenantId = :tenant and t.memberId = :from")
    void reassign(@Param("tenant") UUID tenant, @Param("from") UUID from, @Param("to") UUID to);
}