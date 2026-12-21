package com.lucaspmalvestiti.queroisso.category;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.springframework.data.domain.Sort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.List;
import java.util.Optional;

@SpringBootTest
public class ProductCategoryRepositoryTest {

    @Autowired
    private ProductCategoryRepository productCategoryRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;


    @Test
    void shouldContainAllSeededCategories() {
        List<ProductCategory> productCategories = productCategoryRepository
                .findAll(Sort.by(Sort.Direction.ASC, "id"));
        assertEquals(8, productCategories.size());
        assertAll(
                () -> assertCategory(productCategories.getFirst(),
                                     1L,
                                     "ELECTRONICS",
                                     "Electronics"),
                () -> assertCategory(productCategories.get(1),
                                     2L,
                                     "COMPUTERS_ACCESSORIES",
                                     "Computers & Accessories"),
                () -> assertCategory(productCategories.get(2),
                                     3L,
                                     "HOME_DECOR",
                                     "Home & Decor"),
                () -> assertCategory(productCategories.get(3),
                                     4L,
                                     "APPLIANCES",
                                     "Appliances"),
                () -> assertCategory(productCategories.get(4),
                                     5L,
                                     "SPORTS_OUTDOORS",
                                     "Sports & Outdoors"),
                () -> assertCategory(productCategories.get(5),
                                     6L,
                                     "FASHION_ACCESSORIES",
                                     "Fashion & Accessories"),
                () -> assertCategory(productCategories.get(6),
                                     7L,
                                     "AUTOMOTIVE",
                                     "Automotive"),
                () -> assertCategory(productCategories.get(7),
                                     8L,
                                     "OTHER",
                                     "Other")
        );
    }

    private void assertCategory(
            ProductCategory productCategory,
            long id,
            String code,
            String name) {
        assertEquals(id, productCategory.getId());
        assertEquals(code, productCategory.getCode());
        assertEquals(name, productCategory.getName());
    }

    @Test
    void shouldFindCategoryById() {
        for (long i = 0; i < 8; i++) {
            Optional<ProductCategory> productCategory = productCategoryRepository.findById(i+1);
            assertTrue(productCategory.isPresent());
        }
    }

    @Test
    void shouldEnforceUniqueCategoryCode() {
        String sql = "INSERT INTO product_categories (id, code, name) VALUES (?, ?, ?)";

        assertThrows(DataIntegrityViolationException.class, () -> {
            jdbcTemplate.update(sql, 999L, "ELECTRONICS", "Duplicate Category");
        });
    }

}
