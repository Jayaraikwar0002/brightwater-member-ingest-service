package com.brightwater.repository;

import com.brightwater.entity.Member;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MemberRepository extends JpaRepository<Member, UUID> {

    Optional<Member> findByTenantIdAndId(UUID tenantId, UUID id);

    @Query("select m from Member m " + "where m.tenantId = :tenantId " + "and (m.phone = :phone " + "or (m.birthYear = :year and lower(m.lastName) = :lastName))")
    List<Member> findCandidates(@Param("tenantId") UUID tenantId,
                                @Param("phone") String phone,
                                @Param("year") Integer year,
                                @Param("lastName") String lastName);

    List<Member> findByTenantId(UUID tenantId);
}