package com.ecommerce.warehouse.service;

import com.ecommerce.warehouse.dto.CategoryRequestDTO;
import com.ecommerce.warehouse.entity.Category;
import com.ecommerce.warehouse.exception.DuplicateResourceException;
import com.ecommerce.warehouse.exception.ResourceNotFoundException;
import com.ecommerce.warehouse.repository.CategoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CategoryService {

    private final CategoryRepository categoryRepository;

    public List<Category> getAllCategories() {
        return categoryRepository.findAll();
    }

    public Category getCategoryById(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy danh mục với id = " + id));
    }

    public Category createCategory(CategoryRequestDTO request) {
        String trimmedName = request.getName().trim();
        if (categoryRepository.existsByName(trimmedName, null)) {
            throw new DuplicateResourceException("Tên danh mục '" + trimmedName + "' đã tồn tại");
        }
        Category category = Category.builder()
                .name(trimmedName)
                .description(request.getDescription())
                .build();
        return categoryRepository.insert(category);
    }

    public Category updateCategory(Long id, CategoryRequestDTO request) {
        getCategoryById(id);
        String trimmedName = request.getName().trim();
        if (categoryRepository.existsByName(trimmedName, id)) {
            throw new DuplicateResourceException("Tên danh mục '" + trimmedName + "' đã được sử dụng");
        }
        Category category = Category.builder()
                .name(trimmedName)
                .description(request.getDescription())
                .build();
        return categoryRepository.update(id, category);
    }

    public void deleteCategory(Long id) {
        getCategoryById(id);
        categoryRepository.deleteById(id);
    }
}
