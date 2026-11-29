package ru.practicum.ewm.event.service;

import ru.practicum.ewm.event.dto.EventFullDto;
import ru.practicum.ewm.event.dto.EventShortDto;
import ru.practicum.ewm.event.dto.CreateEventRequest;
import ru.practicum.ewm.event.dto.UpdateEventAdmRequest;
import ru.practicum.ewm.event.dto.UpdateEventUserRequest;
import ru.practicum.ewm.event.model.EventSort;
import ru.practicum.ewm.event.model.EventState;

import java.time.LocalDateTime;
import java.util.List;

public interface EventServiceInterface {

	EventFullDto create(Long userId, CreateEventRequest request);

	List<EventShortDto> getUserEvents(Long userId, Integer from, Integer size);

	EventFullDto getUserEvent(Long userId, Long eventId);

	EventFullDto updateByUser(Long userId, Long eventId, UpdateEventUserRequest request);

	List<EventFullDto> search(List<Long> users,
							  List<EventState> states,
							  List<Long> categories,
							  LocalDateTime rangeStart,
							  LocalDateTime rangeEnd,
							  Integer from,
							  Integer size);

	EventFullDto updateByAdmin(Long eventId, UpdateEventAdmRequest request);

	List<EventShortDto> getPublished(String text,
									 List<Long> categories,
									 Boolean paid,
									 LocalDateTime rangeStart,
									 LocalDateTime rangeEnd,
									 Boolean onlyAvailable,
									 EventSort sort,
									 Integer from,
									 Integer size,
									 String ip);

	EventFullDto getPublishedEvent(Long eventId, String ip);
}
