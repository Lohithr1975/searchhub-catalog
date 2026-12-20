package dev.searchhub.catalog.product;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;

@Service
public class ProductSearchService {
    private static final Sort SEARCH_ORDER = Sort.by(
            Sort.Order.asc("nameKey"), Sort.Order.asc("_id"));

    private final ProductSearchRepository repository;

    public ProductSearchService(ProductSearchRepository repository) {
        this.repository = repository;
    }

    public ProductSearchResponse search(String query, ProductCategory category, int page, int size) {
        String prefix = query.trim().toLowerCase(Locale.ROOT);
        Page<ProductDocument> result = repository.search(
                prefix, category, PageRequest.of(page, size, SEARCH_ORDER));
        List<ProductSummary> items = result.getContent().stream()
                .map(product -> new ProductSummary(product.getId(), product.getName(),
                        product.getCategory(), product.getPriceCents()))
                .toList();
        return new ProductSearchResponse(items, page, size, result.getTotalElements(), result.getTotalPages());
    }
}
