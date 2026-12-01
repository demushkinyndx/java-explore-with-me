package ru.practicum.ewm.category.service;

import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.ewm.category.dto.CategoryDto;
import ru.practicum.ewm.category.dto.NewCategoryDto;
import ru.practicum.ewm.category.mapper.CategoryMapper;
import ru.practicum.ewm.category.model.Category;
import ru.practicum.ewm.category.repository.CategoryRepository;
import ru.practicum.ewm.exception.ConflictException;
import ru.practicum.ewm.exception.NotFoundException;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CategoryService implements CategoryServiceInterface {

	private final CategoryRepository categoryRepository;

	@Override
	public List<CategoryDto> getCategories(Integer from, Integer size) {
		return categoryRepository.findPage(from, size).stream()
				.map(CategoryMapper::toDto)
				.toList();
	}

	@Override
	public CategoryDto getCategory(Long catId) {
		return CategoryMapper.toDto(getOrThrow(catId));
	}

	@Override
	@Transactional
	public CategoryDto create(NewCategoryDto request) {
		if (categoryRepository.existsByName(request.getName())) {
			throw new ConflictException("Категория с именем " + request.getName() + " уже существует");
		}
		try {
			Category category = categoryRepository.saveAndFlush(CategoryMapper.toEntity(request));
			return CategoryMapper.toDto(category);
		} catch (DataIntegrityViolationException exception) {
			throw new ConflictException("Категория с именем " + request.getName() + " уже существует");
		}
	}

	@Override
	@Transactional
	public CategoryDto update(Long catId, CategoryDto request) {
		Category category = getOrThrow(catId);
		if (categoryRepository.existsByNameAndIdNot(request.getName(), catId)) {
			throw new ConflictException("Категория с именем " + request.getName() + " уже существует");
		}
		category.setName(request.getName());
		try {
			categoryRepository.flush();
		} catch (DataIntegrityViolationException exception) {
			throw new ConflictException("Категория с именем " + request.getName() + " уже существует");
		}
		return CategoryMapper.toDto(category);
	}

	@Override
	@Transactional
	public void delete(Long catId) {
		Category category = getOrThrow(catId);
		try {
			categoryRepository.delete(category);
			categoryRepository.flush();
		} catch (DataIntegrityViolationException exception) {
			throw new ConflictException("Существуют события, связанные с категорией");
		}
	}

	private Category getOrThrow(Long catId) {
		return categoryRepository.findById(catId)
				.orElseThrow(() -> new NotFoundException("Категория с id=" + catId + " не найдена"));
	}
}
