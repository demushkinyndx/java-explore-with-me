package ru.practicum.ewm.category.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CategoryDto {

	private Long id;

	@NotBlank(message = "не должно быть пустым")
	@Size(min = 1, max = 50, message = "длина должна быть от {min} до {max}")
	private String name;
}
