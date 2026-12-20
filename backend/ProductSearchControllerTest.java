package dev.searchhub.catalog.product;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ProductSearchController.class)
class ProductSearchControllerTest {
    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ProductSearchService searchService;

    @Test
    void acceptsValidSearchAndReturnsPagedPublicFields() throws Exception {
        when(searchService.search(eq("ALPHA"), eq(ProductCategory.TOOLS), eq(0), eq(2)))
                .thenReturn(new ProductSearchResponse(
                        List.of(new ProductSummary("FIX-001", "Alpha Drill", ProductCategory.TOOLS, 10_000)),
                        0, 2, 3, 2));

        mockMvc.perform(get("/api/products/search")
                        .param("q", " ALPHA ")
                        .param("category", "TOOLS")
                        .param("page", "0")
                        .param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].id").value("FIX-001"))
                .andExpect(jsonPath("$.total").value(3))
                .andExpect(jsonPath("$.totalPages").value(2));
        verify(searchService).search("ALPHA", ProductCategory.TOOLS, 0, 2);
    }

    @Test
    void rejectsUnsupportedCategoryAndInvalidPagination() throws Exception {
        mockMvc.perform(get("/api/products/search").param("category", "TO"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/products/search").param("page", "1001"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/products/search").param("size", "many"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/products/search").param("q", "x".repeat(81)))
                .andExpect(status().isBadRequest());
    }
}
