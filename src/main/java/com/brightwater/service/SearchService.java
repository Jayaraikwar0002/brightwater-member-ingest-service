package com.brightwater.service;


import com.brightwater.dto.SearchItem;
import com.brightwater.dto.SearchResult;
import com.brightwater.entity.Member;
import com.brightwater.repository.MemberSearchRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class SearchService {

    private final MemberSearchRepository members;
    private final UUID tenantId;

    public SearchService(MemberSearchRepository members,
                         @Value("${app.load.tenant-id}") UUID tenantId) {
        this.members = members;
        this.tenantId = tenantId;
    }

    public SearchResult search(String careManager, String language, String gap,
                               UUID cursor, int limit) {
        int size = Math.max(1, Math.min(limit, 100));
        UUID after = cursor == null ? new UUID(0, 0) : cursor;
        List<Member> rows = members.search(tenantId, after, careManager, language, gap,
                PageRequest.of(0, size + 1));
        List<Member> page = rows.subList(0, Math.min(size, rows.size()));
        UUID next = rows.size() > size ? page.get(size - 1).getId() : null;
        return new SearchResult(page.stream()
                .map(m -> new SearchItem(m.getId(), m.getFirstName(), m.getLastName(),
                        m.getCareManager(), m.getPreferredLanguage()))
                .toList(), next);
    }
}