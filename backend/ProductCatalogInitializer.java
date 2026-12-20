package dev.searchhub.catalog.product;

import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.BulkOperations;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;

import java.util.ArrayList;
import java.util.List;

@Configuration
public class ProductCatalogInitializer {
    private static final int GENERATED_PRODUCT_COUNT = 50_000;

    @Bean
    ApplicationRunner initializeCatalog(MongoTemplate mongoTemplate) {
        return args -> {
            mongoTemplate.indexOps(ProductDocument.class).ensureIndex(new Index()
                    .on("active", Sort.Direction.ASC)
                    .on("nameKey", Sort.Direction.ASC)
                    .on("_id", Sort.Direction.ASC)
                    .named("active_name_id"));
            mongoTemplate.indexOps(ProductDocument.class).ensureIndex(new Index()
                    .on("active", Sort.Direction.ASC)
                    .on("category", Sort.Direction.ASC)
                    .on("nameKey", Sort.Direction.ASC)
                    .on("_id", Sort.Direction.ASC)
                    .named("active_category_name_id"));

            if (mongoTemplate.getCollection("products").countDocuments() == 0) {
                seedProducts(mongoTemplate);
            }
        };
    }

    private void seedProducts(MongoTemplate mongoTemplate) {
        List<ProductDocument> products = new ArrayList<>(GENERATED_PRODUCT_COUNT + 7);
        products.add(new ProductDocument("FIX-001", "Alpha Drill", ProductCategory.TOOLS, 10_000, true));
        products.add(new ProductDocument("FIX-002", "Alpha Drill", ProductCategory.TOOLS, 12_000, true));
        products.add(new ProductDocument("FIX-003", "Alpha Driver", ProductCategory.TOOLS, 7_500, true));
        products.add(new ProductDocument("FIX-004", "Alpha Hidden", ProductCategory.TOOLS, 9_000, false));
        products.add(new ProductDocument("FIX-005", "A+B Adapter", ProductCategory.ELECTRONICS, 2_500, true));
        products.add(new ProductDocument("FIX-006", "AB Adapter", ProductCategory.ELECTRONICS, 2_100, true));
        products.add(new ProductDocument("FIX-007", "Alpha Notebook", ProductCategory.OFFICE, 800, true));

        ProductCategory[] categories = ProductCategory.values();
        for (int index = 0; index < GENERATED_PRODUCT_COUNT; index++) {
            String id = "GEN-%05d".formatted(index);
            products.add(new ProductDocument(id, "Item %05d".formatted(index),
                    categories[index % categories.length], 100 + (index % 25_000), index % 17 != 0));
        }

        BulkOperations bulk = mongoTemplate.bulkOps(BulkOperations.BulkMode.UNORDERED, ProductDocument.class);
        bulk.insert(products);
        bulk.execute();
    }
}
