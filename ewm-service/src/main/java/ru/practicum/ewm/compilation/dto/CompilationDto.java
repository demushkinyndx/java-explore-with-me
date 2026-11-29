package ru.practicum.ewm.compilation.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import ru.practicum.ewm.event.dto.EventShortDto;

import java.util.List;

@Data
@NoArgsConstructor
public class CompilationDto {

	// Список событий входящих в подборку
	private List<EventShortDto> events;

	// Идентификатор
	private Long id;

	// Закреплена ли подборка на главной странице сайта
	private Boolean pinned;

	// Заголовок подборки
	private String title;
}
