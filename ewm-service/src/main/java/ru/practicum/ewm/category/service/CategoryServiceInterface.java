package ru.practicum.ewm.category.service;

import ru.practicum.ewm.category.dto.CategoryDto;
import ru.practicum.ewm.category.dto.NewCategoryDto;

import java.util.List;

public interface CategoryServiceInterface {

	List<CategoryDto> getCategories(Integer from, Integer size);

	CategoryDto getCategory(Long catId);

	CategoryDto create(NewCategoryDto request);

	CategoryDto update(Long catId, CategoryDto request);

	void delete(Long catId);
}
