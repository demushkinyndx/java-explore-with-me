package ru.practicum.ewm.category.controller;

import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import ru.practicum.ewm.category.dto.CategoryDto;
import ru.practicum.ewm.category.service.CategoryServiceInterface;

import java.util.List;

@RestController
@RequestMapping("/categories")
@Validated
@RequiredArgsConstructor
public class PublicCategoryController {

	private final CategoryServiceInterface categoryService;

	@GetMapping
	public List<CategoryDto> getCategories(@RequestParam(defaultValue = "0") @Min(value = 0, message = "должно быть не меньше {value}") Integer from,
										   @RequestParam(defaultValue = "10") @Min(value = 1, message = "должно быть не меньше {value}") Integer size) {
		return categoryService.getCategories(from, size);
	}

	@GetMapping("/{catId}")
	public CategoryDto getCategory(@PathVariable Long catId) {
		return categoryService.getCategory(catId);
	}
}
