package ru.practicum.ewm.compilation.controller;

import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import ru.practicum.ewm.compilation.dto.CompilationDto;
import ru.practicum.ewm.compilation.service.CompilationServiceInterface;

import java.util.List;

@RestController
@RequestMapping("/compilations")
@Validated
@RequiredArgsConstructor
public class PublicCompilationController {

	private final CompilationServiceInterface compilationService;

	@GetMapping
	public List<CompilationDto> getCompilations(@RequestParam(required = false) Boolean pinned,
												@RequestParam(defaultValue = "0") @Min(value = 0, message = "должно быть не меньше {value}") Integer from,
												@RequestParam(defaultValue = "10") @Min(value = 1, message = "должно быть не меньше {value}") Integer size) {
		return compilationService.getCompilations(pinned, from, size);
	}

	@GetMapping("/{compId}")
	public CompilationDto getCompilation(@PathVariable Long compId) {
		return compilationService.getCompilation(compId);
	}
}
