package ru.practicum.ewm.event.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.ewm.category.model.Category;
import ru.practicum.ewm.category.repository.CategoryRepository;
import ru.practicum.ewm.event.dto.EventFullDto;
import ru.practicum.ewm.event.dto.EventShortDto;
import ru.practicum.ewm.event.dto.LocationDto;
import ru.practicum.ewm.event.dto.CreateEventRequest;
import ru.practicum.ewm.event.dto.UpdateEventAdmRequest;
import ru.practicum.ewm.event.dto.UpdateEventUserRequest;
import ru.practicum.ewm.event.mapper.EventMapper;
import ru.practicum.ewm.event.model.AdmStateAction;
import ru.practicum.ewm.event.model.Event;
import ru.practicum.ewm.event.model.EventSort;
import ru.practicum.ewm.event.model.EventState;
import ru.practicum.ewm.event.model.Location;
import ru.practicum.ewm.event.model.UserStateAction;
import ru.practicum.ewm.event.repository.EventRepository;
import ru.practicum.ewm.event.repository.EventSearchRepository;
import ru.practicum.ewm.exception.BadRequestException;
import ru.practicum.ewm.exception.ConflictException;
import ru.practicum.ewm.exception.NotFoundException;
import ru.practicum.ewm.request.repository.ConfirmedRequestRepository;
import ru.practicum.ewm.stats.EventStats;
import ru.practicum.ewm.user.model.User;
import ru.practicum.ewm.user.repository.UserRepository;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class EventService implements EventServiceInterface {

	private static final String USER_DATE =
			"Дата начала события должна быть не раньше чем через 2 часа от текущего момента";
	private static final String ADM_DATE_FROM_NOW =
			"Дата начала события должна быть не раньше чем через час от текущего момента";
	private static final String ADM_DATE_FROM_PUBLICATION =
			"Дата начала события должна быть не раньше чем через час от даты публикации";

	private final EventRepository eventRepository;
	private final EventSearchRepository eventSearchRepository;
	private final UserRepository userRepository;
	private final CategoryRepository categoryRepository;
	private final ConfirmedRequestRepository confirmedRequestRepository;
	private final EventStats eventStats;

	@Override
	@Transactional
	public EventFullDto create(Long userId, CreateEventRequest request) {
		checkDateFromNow(request.getEventDate(), 2, USER_DATE);
		Event event = Event.builder()
				.annotation(request.getAnnotation())
				.category(getCategory(request.getCategory()))
				.createdOn(LocalDateTime.now())
				.description(request.getDescription())
				.eventDate(request.getEventDate())
				.initiator(getUser(userId))
				.location(Location.builder()
						.lat(request.getLocation().getLat())
						.lon(request.getLocation().getLon())
						.build())
				.paid(request.getPaid() == null ? Boolean.FALSE : request.getPaid())
				.participantLimit(request.getParticipantLimit() == null ? 0 : request.getParticipantLimit())
				.requestModeration(request.getRequestModeration() == null ? Boolean.TRUE : request.getRequestModeration())
				.state(EventState.PENDING)
				.title(request.getTitle())
				.build();
		return EventMapper.toFull(eventRepository.saveAndFlush(event));
	}

	@Override
	public List<EventShortDto> getUserEvents(Long userId, Integer from, Integer size) {
		return eventRepository.findByInitiatorId(userId, from, size).stream()
				.map(EventMapper::toShort)
				.toList();
	}

	@Override
	public EventFullDto getUserEvent(Long userId, Long eventId) {
		return EventMapper.toFull(getOwned(userId, eventId));
	}

	@Override
	@Transactional
	public EventFullDto updateByUser(Long userId, Long eventId, UpdateEventUserRequest request) {
		Event event = getOwned(userId, eventId);
		if (event.getState() != EventState.PENDING && event.getState() != EventState.CANCELED) {
			throw new ConflictException(
					"Изменить можно только отменённое событие или событие в состоянии ожидания модерации");
		}
		applyChanges(event, request.getAnnotation(), request.getCategory(), request.getDescription(),
				request.getEventDate(), request.getLocation(), request.getPaid(), request.getParticipantLimit(),
				request.getRequestModeration(), request.getTitle());
		if (request.getEventDate() != null) {
			checkDateFromNow(event.getEventDate(), 2, USER_DATE);
		}
		applyUserState(event, request.getStateAction());
		return EventMapper.toFull(event);
	}

	@Override
	public List<EventFullDto> search(List<Long> users,
									 List<EventState> states,
									 List<Long> categories,
									 LocalDateTime rangeStart,
									 LocalDateTime rangeEnd,
									 Integer from,
									 Integer size) {
		if (rangeStart != null && rangeEnd != null && rangeStart.isAfter(rangeEnd)) {
			throw new BadRequestException("Дата начала диапазона не может быть позже даты конца");
		}
		return eventSearchRepository.search(users, states, categories, rangeStart, rangeEnd, from, size).stream()
				.map(EventMapper::toFull)
				.toList();
	}

	@Override
	@Transactional
	public EventFullDto updateByAdmin(Long eventId, UpdateEventAdmRequest request) {
		Event event = eventRepository.findFullById(eventId)
				.orElseThrow(() -> new NotFoundException("Событие с id=" + eventId + " не найдено"));
		applyChanges(event, request.getAnnotation(), request.getCategory(), request.getDescription(),
				request.getEventDate(), request.getLocation(), request.getPaid(), request.getParticipantLimit(),
				request.getRequestModeration(), request.getTitle());
		boolean publishing = request.getStateAction() == AdmStateAction.PUBLISH_EVENT;
		applyAdminState(event, request.getStateAction());
		checkAdminDate(event, request.getEventDate() != null, publishing);
		return EventMapper.toFull(event);
	}

	@Override
	public List<EventShortDto> getPublished(String text,
											 List<Long> categories,
											 Boolean paid,
											 LocalDateTime rangeStart,
											 LocalDateTime rangeEnd,
											 Boolean onlyAvailable,
											 EventSort sort,
											 Integer from,
											 Integer size,
											 String ip) {
		if (rangeStart != null && rangeEnd != null && rangeStart.isAfter(rangeEnd)) {
			throw new BadRequestException("Дата начала диапазона не может быть позже даты конца");
		}
		eventStats.hit("/events", ip);
		LocalDateTime now = LocalDateTime.now();
		List<Event> events = new ArrayList<>(eventSearchRepository.findPublished(
				text, categories, paid, rangeStart, rangeEnd, rangeStart == null && rangeEnd == null, now));
		boolean availableOnly = Boolean.TRUE.equals(onlyAvailable);
		Map<Long, Long> confirmed = Map.of();
		if (availableOnly) {
			confirmed = confirmedRequestRepository.countByEventIds(ids(events));
			Map<Long, Long> confirmedCounts = confirmed;
			events.removeIf(event -> !available(event, confirmedCounts));
		}
		EventSort effectiveSort = sort == null ? EventSort.EVENT_DATE : sort;
		Map<Long, Long> views = Map.of();
		if (effectiveSort == EventSort.VIEWS) {
			views = eventStats.views(ids(events));
			Map<Long, Long> viewCounts = views;
			events.sort(Comparator.comparing((Event event) -> viewCounts.getOrDefault(event.getId(), 0L))
					.reversed()
					.thenComparing(Event::getId));
		} else {
			events.sort(Comparator.comparing(Event::getEventDate).thenComparing(Event::getId));
		}
		events = page(events, from, size);
		if (!availableOnly) {
			confirmed = confirmedRequestRepository.countByEventIds(ids(events));
		}
		if (effectiveSort != EventSort.VIEWS) {
			views = eventStats.views(ids(events));
		}
		Map<Long, Long> confirmedCounts = confirmed;
		Map<Long, Long> viewCounts = views;
		return events.stream()
				.map(event -> EventMapper.toShort(
						event,
						confirmedCounts.getOrDefault(event.getId(), 0L),
						viewCounts.getOrDefault(event.getId(), 0L)))
				.toList();
	}

	@Override
	public EventFullDto getPublishedEvent(Long eventId, String ip) {
		eventStats.hit("/events/" + eventId, ip);
		Event event = eventRepository.findFullById(eventId)
				.filter(found -> found.getState() == EventState.PUBLISHED)
				.orElseThrow(() -> new NotFoundException("Событие с id=" + eventId + " не найдено"));
		long confirmed = confirmedRequestRepository.countByEventIds(List.of(eventId))
				.getOrDefault(eventId, 0L);
		long views = eventStats.views(List.of(eventId)).getOrDefault(eventId, 0L);
		return EventMapper.toFull(event, confirmed, views);
	}

	private List<Long> ids(List<Event> events) {
		return events.stream().map(Event::getId).toList();
	}

	private List<Event> page(List<Event> events, Integer from, Integer size) {
		if (from >= events.size()) {
			return List.of();
		}
		return new ArrayList<>(events.subList(from, Math.min(from + size, events.size())));
	}

	private boolean available(Event event, Map<Long, Long> confirmed) {
		int limit = event.getParticipantLimit() == null ? 0 : event.getParticipantLimit();
		if (limit == 0) {
			return true;
		}
		return confirmed.getOrDefault(event.getId(), 0L) < limit;
	}

	private void applyChanges(Event event,
							  String annotation,
							  Long categoryId,
							  String description,
							  LocalDateTime eventDate,
							  LocationDto location,
							  Boolean paid,
							  Integer participantLimit,
							  Boolean requestModeration,
							  String title) {
		if (annotation != null) {
			event.setAnnotation(annotation);
		}
		if (categoryId != null) {
			event.setCategory(getCategory(categoryId));
		}
		if (description != null) {
			event.setDescription(description);
		}
		if (eventDate != null) {
			event.setEventDate(eventDate);
		}
		applyLocation(event, location);
		if (paid != null) {
			event.setPaid(paid);
		}
		if (participantLimit != null) {
			event.setParticipantLimit(participantLimit);
		}
		if (requestModeration != null) {
			event.setRequestModeration(requestModeration);
		}
		if (title != null) {
			event.setTitle(title);
		}
	}

	private void applyLocation(Event event, LocationDto location) {
		if (location == null) {
			return;
		}
		Location current = event.getLocation();
		if (current == null) {
			current = new Location();
			event.setLocation(current);
		}
		if (location.getLat() != null) {
			current.setLat(location.getLat());
		}
		if (location.getLon() != null) {
			current.setLon(location.getLon());
		}
	}

	private void applyUserState(Event event, UserStateAction action) {
		if (action == null) {
			return;
		}
		if (action == UserStateAction.SEND_TO_REVIEW) {
			if (event.getState() != EventState.CANCELED) {
				throw new ConflictException("Отправить на модерацию можно только отменённое событие");
			}
			event.setState(EventState.PENDING);
			return;
		}
		if (event.getState() != EventState.PENDING) {
			throw new ConflictException("Отменить можно только событие, ожидающее модерации");
		}
		event.setState(EventState.CANCELED);
	}

	private void applyAdminState(Event event, AdmStateAction action) {
		if (action == null) {
			return;
		}
		if (action == AdmStateAction.PUBLISH_EVENT) {
			if (event.getState() != EventState.PENDING) {
				throw new ConflictException("Событие можно публиковать только в состоянии ожидания публикации");
			}
			event.setState(EventState.PUBLISHED);
			event.setPublishedOn(LocalDateTime.now());
			return;
		}
		if (event.getState() == EventState.PUBLISHED) {
			throw new ConflictException("Событие можно отклонить только если оно ещё не опубликовано");
		}
		event.setState(EventState.CANCELED);
	}

	private void checkAdminDate(Event event, boolean dateChanged, boolean publishing) {
		if (event.getState() == EventState.PUBLISHED) {
			checkDate(event.getEventDate(), event.getPublishedOn().plusHours(1), ADM_DATE_FROM_PUBLICATION);
			return;
		}
		if (dateChanged || publishing) {
			checkDateFromNow(event.getEventDate(), 1, ADM_DATE_FROM_NOW);
		}
	}

	private void checkDateFromNow(LocalDateTime eventDate, int hours, String message) {
		checkDate(eventDate, LocalDateTime.now().plusHours(hours), message);
	}

	private void checkDate(LocalDateTime eventDate, LocalDateTime border, String message) {
		if (eventDate.isBefore(border)) {
			throw new ConflictException(message);
		}
	}

	private Event getOwned(Long userId, Long eventId) {
		return eventRepository.findFullByIdAndInitiatorId(eventId, userId)
				.orElseThrow(() -> new NotFoundException("Событие с id=" + eventId + " не найдено"));
	}

	private User getUser(Long userId) {
		return userRepository.findById(userId)
				.orElseThrow(() -> new NotFoundException("Пользователь с id=" + userId + " не найден"));
	}

	private Category getCategory(Long categoryId) {
		return categoryRepository.findById(categoryId)
				.orElseThrow(() -> new NotFoundException("Категория с id=" + categoryId + " не найдена"));
	}
}
