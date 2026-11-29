package ru.practicum.ewm.event.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ru.practicum.ewm.util.DateTimeFormatPatterns;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateEventRequest {

	@NotBlank(message = "не должно быть пустым")
	@Size(min = 20, max = 2000, message = "длина должна быть от {min} до {max}")
	private String annotation;

	@NotNull(message = "не должно быть пустым")
	private Long category;

	@NotBlank(message = "не должно быть пустым")
	@Size(min = 20, max = 7000, message = "длина должна быть от {min} до {max}")
	private String description;

	@NotNull(message = "не должно быть пустым")
	@JsonFormat(pattern = DateTimeFormatPatterns.DATE_TIME)
	private LocalDateTime eventDate;

	@NotNull(message = "не должно быть пустым")
	@Valid
	private LocationDto location;

	private Boolean paid;

	@Min(value = 0, message = "должно быть не меньше {value}")
	private Integer participantLimit;

	private Boolean requestModeration;

	@NotBlank(message = "не должно быть пустым")
	@Size(min = 3, max = 120, message = "длина должна быть от {min} до {max}")
	private String title;
}
