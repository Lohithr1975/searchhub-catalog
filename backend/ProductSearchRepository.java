package dev.searchhub.catalog.product;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface ProductSearchRepository {
    Page<ProductDocument> search(String prefix, ProductCategory category, Pageable pageable);
}
