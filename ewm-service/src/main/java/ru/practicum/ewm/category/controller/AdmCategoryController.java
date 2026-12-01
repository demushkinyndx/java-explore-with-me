package ru.practicum.ewm.category.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import ru.practicum.ewm.category.dto.CategoryDto;
import ru.practicum.ewm.category.dto.NewCategoryDto;
import ru.practicum.ewm.category.service.CategoryServiceInterface;

@RestController
@RequestMapping("/admin/categories")
@RequiredArgsConstructor
public class AdmCategoryController {

	private final CategoryServiceInterface categoryService;

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public CategoryDto create(@Valid @RequestBody NewCategoryDto request) {
		return categoryService.create(request);
	}

	@DeleteMapping("/{catId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void delete(@PathVariable Long catId) {
		categoryService.delete(catId);
	}

	@PatchMapping("/{catId}")
	public CategoryDto update(@PathVariable Long catId, @Valid @RequestBody CategoryDto request) {
		return categoryService.update(catId, request);
	}
}
