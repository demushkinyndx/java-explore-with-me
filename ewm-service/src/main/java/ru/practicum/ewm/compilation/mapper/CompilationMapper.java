package ru.practicum.ewm.compilation.mapper;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import ru.practicum.ewm.compilation.dto.CompilationDto;
import ru.practicum.ewm.compilation.model.Compilation;
import ru.practicum.ewm.event.mapper.EventMapper;
import ru.practicum.ewm.event.model.Event;

import java.util.Comparator;
import java.util.Map;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class CompilationMapper {

	public static CompilationDto toDto(Compilation compilation, Map<Long, Long> confirmed, Map<Long, Long> views) {
		CompilationDto dto = new CompilationDto();
		dto.setId(compilation.getId());
		dto.setPinned(compilation.getPinned());
		dto.setTitle(compilation.getTitle());
		dto.setEvents(compilation.getEvents().stream()
				.sorted(Comparator.comparing(Event::getId))
				.map(event -> EventMapper.toShort(
						event,
						confirmed.getOrDefault(event.getId(), 0L),
						views.getOrDefault(event.getId(), 0L)))
				.toList());
		return dto;
	}
}
