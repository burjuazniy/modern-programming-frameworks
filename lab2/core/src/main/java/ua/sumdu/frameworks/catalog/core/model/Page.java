package ua.sumdu.frameworks.catalog.core.model;

import java.util.List;

/** One page of results; {@code page} is 1-based. */
public record Page<T>(List<T> items, int page, int size, long totalItems) {

    public Page {
        items = List.copyOf(items);
    }

    public int totalPages() {
        return (int) ((totalItems + size - 1) / size);
    }
}
