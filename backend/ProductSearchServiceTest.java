package dev.searchhub.catalog.product;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductSearchServiceTest {
    @Mock
    private ProductSearchRepository repository;

    @Test
    void normalizesPrefixAndRequestsStablePagedSort() {
        ProductDocument item = new ProductDocument(
                "FIX-001", "Alpha Drill", ProductCategory.TOOLS, 10_000, true);
        when(repository.search(org.mockito.ArgumentMatchers.eq("alpha"),
                org.mockito.ArgumentMatchers.eq(ProductCategory.TOOLS),
                org.mockito.ArgumentMatchers.any(Pageable.class)))
                .thenAnswer(invocation -> new PageImpl<>(List.of(item), invocation.getArgument(2), 3));

        ProductSearchResponse response = new ProductSearchService(repository)
                .search(" ALPHA ", ProductCategory.TOOLS, 0, 2);

        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(repository).search(org.mockito.ArgumentMatchers.eq("alpha"),
                org.mockito.ArgumentMatchers.eq(ProductCategory.TOOLS), pageable.capture());
        assertEquals(0, pageable.getValue().getPageNumber());
        assertEquals(2, pageable.getValue().getPageSize());
        assertEquals("nameKey: ASC,_id: ASC", pageable.getValue().getSort().toString());
        assertEquals(3, response.total());
        assertEquals(2, response.totalPages());
        assertEquals("FIX-001", response.items().get(0).id());
    }
}
