package ru.practicum.ewm.event.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ru.practicum.ewm.event.model.AdmStateAction;
import ru.practicum.ewm.util.DateTimeFormatPatterns;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateEventAdmRequest {

	// аннотация
	private String annotation;

	// категория
	private Long category;

	// описание
	private String description;

	// дата и время на которые намечено событие.  "yyyy-MM-dd HH:mm:ss"
	@JsonFormat(pattern = DateTimeFormatPatterns.DATE_TIME)
	private LocalDateTime eventDate;

	// Широта и долгота
	private LocationDto location;

	// флаг платности мероприятия
	private Boolean paid;

	// лимит пользователей
	private Integer participantLimit;

	// премодерация заявок на участие
	private Boolean requestModeration;

	private AdmStateAction stateAction;

	private String title;
}
