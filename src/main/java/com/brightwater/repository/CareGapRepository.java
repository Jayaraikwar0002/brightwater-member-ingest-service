package com.brightwater.repository;

import com.brightwater.entity.CareGap;
import com.brightwater.entity.CareGapId;
import com.brightwater.entity.Member;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;


public interface CareGapRepository extends JpaRepository<CareGap, CareGapId> {

    List<CareGap> findByTenantIdAndMemberId(UUID tenantId, UUID memberId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from CareGap g where g.tenantId = :tenantId and g.memberId = :memberId")
    void deleteForMember(@Param("tenantId") UUID tenantId, @Param("memberId") UUID memberId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update CareGap g set g.contactable = false
            where g.tenantId = :tenantId and g.memberId = :memberId
            """)
    void blockContact(@Param("tenantId") UUID tenantId, @Param("memberId") UUID memberId);

    @Query("select m from Member m, CareGap g "
            + "where g.memberId = m.id and g.tenantId = :tenantId and m.tenantId = :tenantId "
            + "and g.measure = :measure and g.status = 'OPEN' and g.contactable = true "
            + "and lower(m.preferredLanguage) = lower(:language) "
            + "order by m.lastName, m.id")
    List<Member> worklist(@Param("tenantId") UUID tenantId,
                          @Param("measure") String measure,
                          @Param("language") String language,
                          Pageable page);

    long countByTenantIdAndStatus(UUID tenantId, String status);
}


