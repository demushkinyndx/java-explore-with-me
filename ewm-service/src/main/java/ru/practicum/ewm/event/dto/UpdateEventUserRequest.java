package ru.practicum.ewm.event.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ru.practicum.ewm.event.model.UserStateAction;
import ru.practicum.ewm.util.DateTimeFormatPatterns;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateEventUserRequest {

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

	// флага платности мероприятия
	private Boolean paid;

	// лимит пользователей
	private Integer participantLimit;

	// Нужна ли премодерация заявок на участие
	private Boolean requestModeration;

	// состояние (статус) события
	private UserStateAction stateAction;

	@Size(min = 3, max = 120, message = "длина должна быть от {min} до {max}")
	private String title;
}
