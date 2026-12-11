package ru.practicum.ewm.event.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import ru.practicum.ewm.event.dto.EventFullDto;
import ru.practicum.ewm.event.dto.EventShortDto;
import ru.practicum.ewm.event.model.EventSort;
import ru.practicum.ewm.event.service.EventServiceInterface;
import ru.practicum.ewm.util.DateTimeFormatPatterns;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/events")
@Validated
@RequiredArgsConstructor
public class PublicEventController {

	private final EventServiceInterface eventService;

	@GetMapping
	public List<EventShortDto> getEvents(@RequestParam(required = false) String text,
										 @RequestParam(required = false) List<Long> categories,
										 @RequestParam(required = false) Boolean paid,
										 @RequestParam(required = false) @DateTimeFormat(pattern = DateTimeFormatPatterns.DATE_TIME) LocalDateTime rangeStart,
										 @RequestParam(required = false) @DateTimeFormat(pattern = DateTimeFormatPatterns.DATE_TIME) LocalDateTime rangeEnd,
										 @RequestParam(defaultValue = "false") Boolean onlyAvailable,
										 @RequestParam(required = false) EventSort sort,
										 @RequestParam(defaultValue = "0") @Min(value = 0, message = "должно быть не меньше {value}") Integer from,
										 @RequestParam(defaultValue = "10") @Min(value = 1, message = "должно быть не меньше {value}") Integer size,
										 HttpServletRequest request) {
		return eventService.getPublished(text, categories, paid, rangeStart, rangeEnd, onlyAvailable, sort, from, size,
				request.getRemoteAddr());
	}

	@GetMapping("/{id}")
	public EventFullDto getEvent(@PathVariable Long id, HttpServletRequest request) {
		return eventService.getPublishedEvent(id, request.getRemoteAddr());
	}
}
