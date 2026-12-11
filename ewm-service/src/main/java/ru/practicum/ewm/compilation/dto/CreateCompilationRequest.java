package ru.practicum.ewm.compilation.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
public class CreateCompilationRequest {

	// спиоок id событий входящих в подборке
	private List<Long> events;

	// закреп на главной
	private Boolean pinned;

	@NotBlank(message = "не должно быть пустым")
	@Size(min = 1, max = 50, message = "длина должна быть от {min} до {max}")
	private String title;
}
