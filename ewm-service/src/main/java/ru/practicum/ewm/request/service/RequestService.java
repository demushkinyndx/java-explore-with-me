package ru.practicum.ewm.request.service;

import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.ewm.event.model.Event;
import ru.practicum.ewm.event.model.EventState;
import ru.practicum.ewm.event.repository.EventRepository;
import ru.practicum.ewm.exception.BadRequestException;
import ru.practicum.ewm.exception.ConflictException;
import ru.practicum.ewm.exception.NotFoundException;
import ru.practicum.ewm.request.dto.EventRequestStatusUpdateRequest;
import ru.practicum.ewm.request.dto.EventRequestStatusUpdateResult;
import ru.practicum.ewm.request.dto.ParticipationRequestDto;
import ru.practicum.ewm.request.mapper.RequestMapper;
import ru.practicum.ewm.request.model.ParticipationRequest;
import ru.practicum.ewm.request.model.RequestStatus;
import ru.practicum.ewm.request.model.RequestStatusAction;
import ru.practicum.ewm.request.repository.RequestRepository;
import ru.practicum.ewm.user.model.User;
import ru.practicum.ewm.user.repository.UserRepository;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RequestService implements RequestServiceInterface {

	private static final String LIMIT_REACHED = "Достигнут лимит заявок на участие";

	private final RequestRepository requestRepository;
	private final EventRepository eventRepository;
	private final UserRepository userRepository;

	@Override
	@Transactional
	public ParticipationRequestDto create(Long userId, Long eventId) {
		User requester = getUser(userId);
		Event event = getEvent(eventId);
		if (event.getInitiator().getId().equals(userId)) {
			throw new ConflictException("Инициатор не может подать заявку на своё событие");
		}
		if (event.getState() != EventState.PUBLISHED) {
			throw new ConflictException("Нельзя участвовать в неопубликованном событии");
		}
		if (requestRepository.existsByEventIdAndRequesterId(eventId, userId)) {
			throw new ConflictException("Заявка на участие в этом событии уже существует");
		}
		long confirmed = requestRepository.countByEventIdAndStatus(eventId, RequestStatus.CONFIRMED);
		if (limitReached(event, confirmed)) {
			throw new ConflictException(LIMIT_REACHED);
		}
		RequestStatus status = autoConfirm(event) ? RequestStatus.CONFIRMED : RequestStatus.PENDING;
		ParticipationRequest request = new ParticipationRequest();
		request.setEvent(event);
		request.setRequester(requester);
		request.setStatus(status);
		request.setCreated(LocalDateTime.now());
		try {
			return RequestMapper.toDto(requestRepository.saveAndFlush(request));
		} catch (DataIntegrityViolationException exception) {
			throw new ConflictException("Заявка на участие в этом событии уже существует");
		}
	}

	@Override
	public List<ParticipationRequestDto> getUserRequests(Long userId) {
		if (!userRepository.existsById(userId)) {
			throw new NotFoundException("Пользователь с id=" + userId + " не найден");
		}
		return requestRepository.findByRequesterIdOrderByIdAsc(userId).stream()
				.map(RequestMapper::toDto)
				.toList();
	}

	@Override
	public List<ParticipationRequestDto> getEventRequests(Long userId, Long eventId) {
		getOwnedEvent(userId, eventId);
		return requestRepository.findByEventIdOrderByIdAsc(eventId).stream()
				.map(RequestMapper::toDto)
				.toList();
	}

	@Override
	@Transactional
	public EventRequestStatusUpdateResult updateStatus(Long userId,
														Long eventId,
														EventRequestStatusUpdateRequest update) {
		Event event = getOwnedEvent(userId, eventId);
		if (update.getStatus() == null) {
			throw new BadRequestException("Не указан статус заявки");
		}
		List<ParticipationRequest> selected = loadPending(eventId, update.getRequestIds());
		List<ParticipationRequest> confirmed = new ArrayList<>();
		List<ParticipationRequest> rejected = new ArrayList<>();
		if (update.getStatus() == RequestStatusAction.REJECTED) {
			for (ParticipationRequest request : selected) {
				request.setStatus(RequestStatus.REJECTED);
				rejected.add(request);
			}
			return result(confirmed, rejected);
		}
		long confirmedCount = requestRepository.countByEventIdAndStatus(eventId, RequestStatus.CONFIRMED);
		if (!selected.isEmpty() && limitReached(event, confirmedCount)) {
			throw new ConflictException(LIMIT_REACHED);
		}
		for (ParticipationRequest request : selected) {
			if (limitReached(event, confirmedCount)) {
				request.setStatus(RequestStatus.REJECTED);
				rejected.add(request);
			} else {
				request.setStatus(RequestStatus.CONFIRMED);
				confirmed.add(request);
				confirmedCount++;
			}
		}
		if (!selected.isEmpty() && limitReached(event, confirmedCount)) {
			requestRepository.flush();
			for (ParticipationRequest pending : requestRepository.findByEventIdAndStatus(eventId, RequestStatus.PENDING)) {
				pending.setStatus(RequestStatus.REJECTED);
				rejected.add(pending);
			}
		}
		return result(confirmed, rejected);
	}

	@Override
	@Transactional
	public ParticipationRequestDto cancel(Long userId, Long requestId) {
		ParticipationRequest request = requestRepository.findByIdAndRequesterId(requestId, userId)
				.orElseThrow(() -> new NotFoundException("Заявка с id=" + requestId + " не найдена"));
		request.setStatus(RequestStatus.CANCELED);
		return RequestMapper.toDto(request);
	}

	private List<ParticipationRequest> loadPending(Long eventId, List<Long> requestIds) {
		if (requestIds == null || requestIds.isEmpty()) {
			return List.of();
		}
		List<Long> uniqueIds = new ArrayList<>();
		for (Long requestId : requestIds) {
			if (requestId == null) {
				throw new BadRequestException("Не указан идентификатор заявки");
			}
			if (!uniqueIds.contains(requestId)) {
				uniqueIds.add(requestId);
			}
		}
		List<ParticipationRequest> selected = new ArrayList<>();
		for (Long requestId : uniqueIds) {
			ParticipationRequest request = requestRepository.findByIdAndEventId(requestId, eventId)
					.orElseThrow(() -> new NotFoundException("Заявка с id=" + requestId + " не найдена"));
			if (request.getStatus() != RequestStatus.PENDING) {
				throw new ConflictException("Статус можно изменить только у заявки в состоянии ожидания");
			}
			selected.add(request);
		}
		return selected;
	}

	private EventRequestStatusUpdateResult result(List<ParticipationRequest> confirmed,
												   List<ParticipationRequest> rejected) {
		EventRequestStatusUpdateResult result = new EventRequestStatusUpdateResult();
		result.setConfirmedRequests(confirmed.stream().map(RequestMapper::toDto).toList());
		result.setRejectedRequests(rejected.stream().map(RequestMapper::toDto).toList());
		return result;
	}

	private boolean autoConfirm(Event event) {
		return Boolean.FALSE.equals(event.getRequestModeration())
				|| event.getParticipantLimit() == null
				|| event.getParticipantLimit() == 0;
	}

	private boolean limitReached(Event event, long confirmed) {
		Integer limit = event.getParticipantLimit();
		return limit != null && limit > 0 && confirmed >= limit;
	}

	private Event getOwnedEvent(Long userId, Long eventId) {
		return eventRepository.findFullById(eventId)
				.filter(event -> event.getInitiator().getId().equals(userId))
				.orElseThrow(() -> new NotFoundException("Событие с id=" + eventId + " не найдено"));
	}

	private Event getEvent(Long eventId) {
		return eventRepository.findFullById(eventId)
				.orElseThrow(() -> new NotFoundException("Событие с id=" + eventId + " не найдено"));
	}

	private User getUser(Long userId) {
		return userRepository.findById(userId)
				.orElseThrow(() -> new NotFoundException("Пользователь с id=" + userId + " не найден"));
	}
}
