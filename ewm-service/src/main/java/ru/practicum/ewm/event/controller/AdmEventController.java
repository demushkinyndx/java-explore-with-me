package ru.practicum.ewm.event.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import ru.practicum.ewm.event.dto.EventFullDto;
import ru.practicum.ewm.event.dto.UpdateEventAdmRequest;
import ru.practicum.ewm.event.model.EventState;
import ru.practicum.ewm.event.service.EventServiceInterface;
import ru.practicum.ewm.util.DateTimeFormatPatterns;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/admin/events")
@Validated
@RequiredArgsConstructor
public class AdmEventController {

	private final EventServiceInterface eventService;

	@GetMapping
	public List<EventFullDto> search(@RequestParam(required = false) List<Long> users,
									 @RequestParam(required = false) List<EventState> states,
									 @RequestParam(required = false) List<Long> categories,
									 @RequestParam(required = false) @DateTimeFormat(pattern = DateTimeFormatPatterns.DATE_TIME) LocalDateTime rangeStart,
									 @RequestParam(required = false) @DateTimeFormat(pattern = DateTimeFormatPatterns.DATE_TIME) LocalDateTime rangeEnd,
									 @RequestParam(defaultValue = "0") @Min(value = 0, message = "должно быть не меньше {value}") Integer from,
									 @RequestParam(defaultValue = "10") @Min(value = 1, message = "должно быть не меньше {value}") Integer size) {
		return eventService.search(users, states, categories, rangeStart, rangeEnd, from, size);
	}

	@PatchMapping("/{eventId}")
	public EventFullDto update(@PathVariable Long eventId, @Valid @RequestBody UpdateEventAdmRequest request) {
		return eventService.updateByAdmin(eventId, request);
	}
}
