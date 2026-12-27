package com.brightwater.controller;

import com.brightwater.entity.Member;
import com.brightwater.repository.MemberSearchRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api")
public class SearchController {

    record Item(UUID id, String firstName, String lastName, String careManager,
                String preferredLanguage) {
    }

    record Result(List<Item> items, UUID nextCursor) {
    }

    private final MemberSearchRepository members;
    private final UUID tenantId;

    SearchController(MemberSearchRepository members,
                     @Value("${app.load.tenant-id}") UUID tenantId) {
        this.members = members;
        this.tenantId = tenantId;
    }

    @GetMapping("/members")
    public Result search(@RequestParam(name = "careManager", required = false) String careManager,
                         @RequestParam(name = "language", required = false) String language,
                         @RequestParam(name = "gap", required = false) String gap,
                         @RequestParam(name = "cursor", required = false) UUID cursor,
                         @RequestParam(name = "limit", defaultValue = "20") int limit) {
        int size = Math.max(1, Math.min(limit, 100));
        UUID after = cursor == null ? new UUID(0, 0) : cursor;
        // One extra row tells us whether another page exists
        List<Member> rows = members.search(tenantId, after, careManager, language, gap,
                PageRequest.of(0, size + 1));
        List<Member> page = rows.subList(0, Math.min(size, rows.size()));
        UUID next = rows.size() > size ? page.get(size - 1).getId() : null;
        return new Result(page.stream()
                .map(m -> new Item(m.getId(), m.getFirstName(), m.getLastName(),
                        m.getCareManager(), m.getPreferredLanguage()))
                .toList(), next);
    }
}
