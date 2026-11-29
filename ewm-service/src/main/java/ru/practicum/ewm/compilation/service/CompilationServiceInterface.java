package ru.practicum.ewm.compilation.service;

import ru.practicum.ewm.compilation.dto.CompilationDto;
import ru.practicum.ewm.compilation.dto.CreateCompilationRequest;
import ru.practicum.ewm.compilation.dto.UpdateCompilationRequest;

import java.util.List;

public interface CompilationServiceInterface {

	CompilationDto create(CreateCompilationRequest request);

	void delete(Long compId);

	CompilationDto update(Long compId, UpdateCompilationRequest request);

	List<CompilationDto> getCompilations(Boolean pinned, Integer from, Integer size);

	CompilationDto getCompilation(Long compId);
}
