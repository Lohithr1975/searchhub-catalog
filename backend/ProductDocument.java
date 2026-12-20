package dev.searchhub.catalog.product;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.Locale;

@Document("products")
public class ProductDocument {
    @Id
    private String id;
    private String name;
    private String nameKey;
    private ProductCategory category;
    private int priceCents;
    private boolean active;

    protected ProductDocument() {
    }

    public ProductDocument(String id, String name, ProductCategory category, int priceCents, boolean active) {
        this.id = id;
        this.name = name;
        this.nameKey = name.toLowerCase(Locale.ROOT);
        this.category = category;
        this.priceCents = priceCents;
        this.active = active;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getNameKey() {
        return nameKey;
    }

    public ProductCategory getCategory() {
        return category;
    }

    public int getPriceCents() {
        return priceCents;
    }

    public boolean isActive() {
        return active;
    }
}
