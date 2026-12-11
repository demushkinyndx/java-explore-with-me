package ru.practicum.ewm.event.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ru.practicum.ewm.category.dto.CategoryDto;
import ru.practicum.ewm.user.dto.UserShortDto;
import ru.practicum.ewm.util.DateTimeFormatPatterns;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EventShortDto {

	// Краткое описание
	private String annotation;

	// Категория
	private CategoryDto category;

	// Количество одобренных заявок на участие в данном событии
	private Long confirmedRequests;

	// Дата и время на которые намечено событие ("yyyy-MM-dd HH:mm:ss")
	@JsonFormat(pattern = DateTimeFormatPatterns.DATE_TIME)
	private LocalDateTime eventDate;

	// Идентификатор
	private Long id;

	// Пользователь (краткая информация)
	private UserShortDto initiator;

	// Нужно ли оплачивать участие
	private Boolean paid;

	// Заголовок
	private String title;

	// Количество просмотрев события
	private Long views;
}
