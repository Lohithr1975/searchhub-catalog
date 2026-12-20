package dev.searchhub.catalog.product;

import java.util.List;

public record ProductSearchResponse(
        List<ProductSummary> items,
        int page,
        int size,
        long total,
        int totalPages) {
}
