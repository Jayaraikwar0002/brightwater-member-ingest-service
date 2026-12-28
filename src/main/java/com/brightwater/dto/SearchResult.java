package com.brightwater.dto;


import java.util.List;
import java.util.UUID;

public class SearchResult {
    private final List<SearchItem> items;
    private final UUID nextCursor;

    public SearchResult(List<SearchItem> items, UUID nextCursor) {
        this.items = items;
        this.nextCursor = nextCursor;
    }

    public List<SearchItem> getItems() {
        return items;
    }

    public UUID getNextCursor() {
        return nextCursor;
    }
}