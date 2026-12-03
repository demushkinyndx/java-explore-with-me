package ru.practicum.ewm.compilation.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
public class UpdateCompilationRequest {

	private List<Long> events;

	private Boolean pinned;

	@Size(min = 1, max = 50, message = "длина должна быть от {min} до {max}")
	private String title;
}
