package dev.searchhub.catalog.product;

import org.junit.jupiter.api.Test;

import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MongoProductSearchRepositoryTest {
    @Test
    void treatsRegexMetacharactersAsLiteralPrefixText() {
        Pattern plusPrefix = MongoProductSearchRepository.literalPrefixPattern("a+b");
        assertTrue(plusPrefix.matcher("a+b adapter").lookingAt());
        assertFalse(plusPrefix.matcher("ab adapter").lookingAt());

        Pattern dotStarPrefix = MongoProductSearchRepository.literalPrefixPattern(".*");
        assertFalse(dotStarPrefix.matcher("anything").lookingAt());
        assertTrue(dotStarPrefix.matcher(".* adapter").lookingAt());
    }
}
