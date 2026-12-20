package dev.searchhub.catalog.product;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.regex.Pattern;

@Repository
public class MongoProductSearchRepository implements ProductSearchRepository {
    private final MongoTemplate mongoTemplate;

    public MongoProductSearchRepository(MongoTemplate mongoTemplate) {
        this.mongoTemplate = mongoTemplate;
    }

    @Override
    public Page<ProductDocument> search(String prefix, ProductCategory category, Pageable pageable) {
        Criteria criteria = Criteria.where("active").is(true);
        if (!prefix.isEmpty()) {
            criteria.and("nameKey").regex(literalPrefixPattern(prefix));
        }
        if (category != null) {
            criteria.and("category").is(category);
        }

        Query query = Query.query(criteria);
        long total = mongoTemplate.count(query, ProductDocument.class);
        List<ProductDocument> items = mongoTemplate.find(query.with(pageable), ProductDocument.class);
        return new PageImpl<>(items, pageable, total);
    }

    static Pattern literalPrefixPattern(String prefix) {
        StringBuilder regex = new StringBuilder("^");
        for (char character : prefix.toCharArray()) {
            if ("\\.^$|?*+()[]{}".indexOf(character) >= 0) {
                regex.append('\\');
            }
            regex.append(character);
        }
        return Pattern.compile(regex.toString());
    }
}
