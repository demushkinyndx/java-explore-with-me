package ru.practicum.ewm.event.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import ru.practicum.ewm.event.dto.EventFullDto;
import ru.practicum.ewm.event.dto.EventShortDto;
import ru.practicum.ewm.event.dto.CreateEventRequest;
import ru.practicum.ewm.event.dto.UpdateEventUserRequest;
import ru.practicum.ewm.event.service.EventServiceInterface;

import java.util.List;

@RestController
@RequestMapping("/users/{userId}/events")
@Validated
@RequiredArgsConstructor
public class PrivateEventController {

	private final EventServiceInterface eventService;

	@GetMapping
	public List<EventShortDto> getEvents(@PathVariable Long userId,
										 @RequestParam(defaultValue = "0") @Min(value = 0, message = "должно быть не меньше {value}") Integer from,
										 @RequestParam(defaultValue = "10") @Min(value = 1, message = "должно быть не меньше {value}") Integer size) {
		return eventService.getUserEvents(userId, from, size);
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public EventFullDto create(@PathVariable Long userId, @Valid @RequestBody CreateEventRequest request) {
		return eventService.create(userId, request);
	}

	@GetMapping("/{eventId}")
	public EventFullDto getEvent(@PathVariable Long userId, @PathVariable Long eventId) {
		return eventService.getUserEvent(userId, eventId);
	}

	@PatchMapping("/{eventId}")
	public EventFullDto update(@PathVariable Long userId,
							   @PathVariable Long eventId,
							   @Valid @RequestBody UpdateEventUserRequest request) {
		return eventService.updateByUser(userId, eventId, request);
	}
}
