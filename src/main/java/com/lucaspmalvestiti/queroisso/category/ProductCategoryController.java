package com.lucaspmalvestiti.queroisso.category;

import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class ProductCategoryController {

    private final ProductCategoryRepository productCategoryRepository;

    public ProductCategoryController(ProductCategoryRepository productCategoryRepository) {
        this.productCategoryRepository = productCategoryRepository;
    }

    @GetMapping("/api/categories")
    public List<ProductCategoryResponse> getAllProductCategories() {
        return productCategoryRepository.findAll(Sort.by(Sort.Direction.ASC, "id"))
                .stream().map(this::toResponse).toList();
    }

    private ProductCategoryResponse toResponse(ProductCategory productCategory) {
        return new ProductCategoryResponse(
                productCategory.getId(),
                productCategory.getCode(),
                productCategory.getName()
        );
    }
}
