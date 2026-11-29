package ru.practicum.ewm.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ru.practicum.ewm.user.validation.Email;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateUserRequest {

	@NotBlank(message = "не должно быть пустым")
	@Size(min = 6, max = 254, message = "длина должна быть от {min} до {max}")
	@Email
	private String email;

	@NotBlank(message = "не должно быть пустым")
	@Size(min = 2, max = 250, message = "длина должна быть от {min} до {max}")
	private String name;
}
