package dev.searchhub.catalog.product;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/products")
public class ProductSearchController {
    private final ProductSearchService searchService;

    public ProductSearchController(ProductSearchService searchService) {
        this.searchService = searchService;
    }

    @GetMapping("/search")
    public ProductSearchResponse search(
            @RequestParam(defaultValue = "") String q,
            @RequestParam(defaultValue = "") String category,
            @RequestParam(defaultValue = "0") String page,
            @RequestParam(defaultValue = "20") String size) {
        String trimmedQuery = q.trim();
        if (trimmedQuery.length() > 80) {
            throw badRequest("q must be at most 80 characters after trimming");
        }

        ProductCategory parsedCategory = parseCategory(category);
        int parsedPage = parseInteger("page", page);
        int parsedSize = parseInteger("size", size);
        if (parsedPage < 0 || parsedPage > 1000) {
            throw badRequest("page must be between 0 and 1000");
        }
        if (parsedSize < 1 || parsedSize > 100) {
            throw badRequest("size must be between 1 and 100");
        }
        return searchService.search(trimmedQuery, parsedCategory, parsedPage, parsedSize);
    }

    private ProductCategory parseCategory(String value) {
        String trimmed = value.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        try {
            return ProductCategory.valueOf(trimmed);
        } catch (IllegalArgumentException exception) {
            throw badRequest("category must be TOOLS, OFFICE, or ELECTRONICS");
        }
    }

    private int parseInteger(String parameter, String value) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException exception) {
            throw badRequest(parameter + " must be an integer");
        }
    }

    private ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
