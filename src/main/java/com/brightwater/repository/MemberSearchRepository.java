package com.brightwater.repository;

import com.brightwater.entity.Member;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface MemberSearchRepository extends Repository<Member, UUID> {

    @Query("select m from Member m " + "where m.tenantId = :tenantId and m.id > :cursor "
            + "and (:careManager is null or m.careManager = :careManager) "
            + "and (:language is null or lower(m.preferredLanguage) = lower(:language)) "
            + "and (:gap is null or exists (select g.memberId from CareGap g "
            + "where g.tenantId = :tenantId and g.memberId = m.id "
            + "and g.measure = :gap and g.status = 'OPEN')) "
            + "order by m.id")
    List<Member> search(@Param("tenantId") UUID tenantId,
                        @Param("cursor") UUID cursor,
                        @Param("careManager") String careManager,
                        @Param("language") String language,
                        @Param("gap") String gap,
                        Pageable page);

    @Query("select m from Member m " + "where m.tenantId = :tenantId and m.careManager = :careManager "
            + "and m.doNotContact = false and m.deceased = false "
            + "and exists (select g.memberId from CareGap g "
            + "where g.tenantId = :tenantId and g.memberId = m.id "
            + "and g.status = 'OPEN' and g.contactable = true)")
    List<Member> callable(@Param("tenantId") UUID tenantId,
                          @Param("careManager") String careManager);
}