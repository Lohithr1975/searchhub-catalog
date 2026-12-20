package dev.searchhub.catalog.product;

import com.mongodb.ExplainVerbosity;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Sorts;
import org.bson.Document;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Arrays;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "de.flapdoodle.mongodb.embedded.version=7.0.26",
        "spring.data.mongodb.uri=mongodb://localhost:27017/searchhub-integration"
})
@AutoConfigureMockMvc
@DirtiesContext
class ProductSearchIntegrationTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private MongoTemplate mongoTemplate;

    @Autowired
    private ProductSearchService searchService;

    @Test
    void searchesActiveProductsWithCategoryAndStablePagination() throws Exception {
        mockMvc.perform(get("/api/products/search")
                        .param("q", " ALPHA ")
                        .param("category", "TOOLS")
                        .param("page", "0")
                        .param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].id").value("FIX-001"))
                .andExpect(jsonPath("$.items[1].id").value("FIX-002"))
                .andExpect(jsonPath("$.items[0].active").doesNotExist())
                .andExpect(jsonPath("$.total").value(3))
                .andExpect(jsonPath("$.totalPages").value(2));

        mockMvc.perform(get("/api/products/search")
                        .param("q", "alpha")
                        .param("category", "TOOLS")
                        .param("page", "1")
                        .param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].id").value("FIX-003"))
                .andExpect(jsonPath("$.total").value(3));

        mockMvc.perform(get("/api/products/search")
                        .param("q", "alpha")
                        .param("category", "TOOLS")
                        .param("page", "2")
                        .param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items").isEmpty())
                .andExpect(jsonPath("$.total").value(3));
    }

    @Test
    void searchesLiteralRegexCharactersAndCombinesExactCategory() throws Exception {
        mockMvc.perform(get("/api/products/search").param("q", "A+B"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].id").value("FIX-005"))
                .andExpect(jsonPath("$.total").value(1));

        mockMvc.perform(get("/api/products/search").param("q", ".*"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(0))
                .andExpect(jsonPath("$.totalPages").value(0));

        mockMvc.perform(get("/api/products/search")
                        .param("q", "alpha")
                        .param("category", "OFFICE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].id").value("FIX-007"))
                .andExpect(jsonPath("$.total").value(1));
    }

    @Test
    void rejectsInvalidSearchParameters() throws Exception {
        mockMvc.perform(get("/api/products/search").param("category", "TO"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/products/search").param("page", "-1"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/products/search").param("page", "1001"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/products/search").param("size", "0"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/products/search").param("size", "101"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/products/search").param("size", "many"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/products/search").param("q", "x".repeat(81)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createsSearchIndexesAndUsesAnIndexForPrefixQuery() {
        assertTrue(mongoTemplate.indexOps(ProductDocument.class).getIndexInfo().stream()
                .anyMatch(index -> index.getName().equals("active_name_id")));
        assertTrue(mongoTemplate.indexOps(ProductDocument.class).getIndexInfo().stream()
                .anyMatch(index -> index.getName().equals("active_category_name_id")));

        Document explain = mongoTemplate.getCollection("products")
                .find(Filters.and(Filters.eq("active", true), Filters.regex("nameKey", "^alpha")))
                .sort(Sorts.ascending("nameKey", "_id"))
                .limit(20)
                .explain(ExplainVerbosity.EXECUTION_STATS);
        assertTrue(explain.toJson().contains("IXSCAN"), explain.toJson());
    }

    @Test
        void reportsWarmBroadSearchLatencyAndQueryPlan() {
        for (int index = 0; index < 10; index++) {
            searchService.search("", null, 0, 20);
        }

        long[] durations = new long[60];
        for (int index = 0; index < durations.length; index++) {
            long start = System.nanoTime();
            searchService.search("", null, 0, 20);
            durations[index] = System.nanoTime() - start;
        }
        Arrays.sort(durations);

        Document explain = mongoTemplate.getCollection("products")
                .find(Filters.eq("active", true))
                .sort(Sorts.ascending("nameKey", "_id"))
                .limit(20)
                .explain(ExplainVerbosity.EXECUTION_STATS);
        Document queryPlanner = explain.get("queryPlanner", Document.class);
        Document executionStats = explain.get("executionStats", Document.class);
        String winningPlan = queryPlanner.get("winningPlan", Document.class).toJson();
        assertTrue(winningPlan.contains("IXSCAN"), winningPlan);
        Runtime runtime = Runtime.getRuntime();
        System.out.printf(Locale.ROOT,
                "BENCHMARK os=%s processors=%d maxHeapMb=%d java=%s seedCount=%d runs=60 warmups=10 p50Ms=%.3f p95Ms=%.3f maxMs=%.3f planHasIxscan=true keysExamined=%s docsExamined=%s nReturned=%s%n",
                System.getProperty("os.name"), runtime.availableProcessors(),
                runtime.maxMemory() / (1024 * 1024), System.getProperty("java.version"),
                mongoTemplate.getCollection("products").countDocuments(),
                milliseconds(durations[29]), milliseconds(durations[56]),
                milliseconds(durations[59]), executionStats.get("totalKeysExamined"),
                executionStats.get("totalDocsExamined"), executionStats.get("nReturned"));
        assertEquals(50_007, mongoTemplate.getCollection("products").countDocuments());
    }

    private double milliseconds(long nanos) {
        return nanos / 1_000_000.0;
    }
}