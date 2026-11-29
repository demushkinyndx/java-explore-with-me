package ru.practicum.ewm.event.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ru.practicum.ewm.category.dto.CategoryDto;
import ru.practicum.ewm.event.model.EventState;
import ru.practicum.ewm.user.dto.UserShortDto;
import ru.practicum.ewm.util.DateTimeFormatPatterns;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class EventFullDto {

	// Краткое описание
	private String annotation;

	// Категория
	private CategoryDto category;

	// Количество одобренных заявок на участие в данном событии
	private Long confirmedRequests;

	// Дата и время создания события (в формате "yyyy-MM-dd HH:mm:ss")
	@JsonFormat(pattern = DateTimeFormatPatterns.DATE_TIME)
	private LocalDateTime createdOn;

	// Полное описание события
	private String description;

	// Дата и время на которые намечено событие (в формате "yyyy-MM-dd HH:mm:ss")
	@JsonFormat(pattern = DateTimeFormatPatterns.DATE_TIME)
	private LocalDateTime eventDate;

	private Long id;

	// Пользователь (краткая информация)
	private UserShortDto initiator;

	// Широта и долгота места проведения события
	private LocationDto location;

	// Нужно ли оплачивать участие
	private Boolean paid;

	// Ограничение на количество участников. Значение 0 - означает отсутствие ограничения
	private Integer participantLimit;

	// Дата и время публикации события (в формате "yyyy-MM-dd HH:mm:ss")
	@JsonFormat(pattern = DateTimeFormatPatterns.DATE_TIME)
	private LocalDateTime publishedOn;

	// Нужна ли премодерация заявок на участие
	private Boolean requestModeration;

	// Список состояний жизненного цикла события
	private EventState state;

	// Заголовок
	private String title;

	// Количество просмотрев события
	private Long views;
}
