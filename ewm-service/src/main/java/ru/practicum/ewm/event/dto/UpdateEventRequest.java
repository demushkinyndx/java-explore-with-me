package ru.practicum.ewm.event.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import ru.practicum.ewm.util.DateTimeFormatPatterns;

import java.time.LocalDateTime;

// Общие поля для изменения события пользователем и администратором
@Getter
@Setter
@NoArgsConstructor
public class UpdateEventRequest {

	// аннотация
	@Size(min = 20, max = 2000, message = "длина должна быть от {min} до {max}")
	private String annotation;

	// категория
	private Long category;

	// описание
	@Size(min = 20, max = 7000, message = "длина должна быть от {min} до {max}")
	private String description;

	// дата и время на которые намечено событие. "yyyy-MM-dd HH:mm:ss"
	@JsonFormat(pattern = DateTimeFormatPatterns.DATE_TIME)
	private LocalDateTime eventDate;

	// Широта и долгота места события
	@Valid
	private LocationDto location;

	// флаг платности мероприятия
	private Boolean paid;

	// лимит пользователей
	@Min(value = 0, message = "должно быть не меньше {value}")
	private Integer participantLimit;

	// Нужна ли премодерация заявок на участие
	private Boolean requestModeration;

	// заголовок
	@Size(min = 3, max = 120, message = "длина должна быть от {min} до {max}")
	private String title;
}
