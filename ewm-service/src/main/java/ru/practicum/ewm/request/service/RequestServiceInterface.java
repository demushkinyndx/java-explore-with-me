package ru.practicum.ewm.request.service;

import ru.practicum.ewm.request.dto.EventRequestStatusUpdateRequest;
import ru.practicum.ewm.request.dto.EventRequestStatusUpdateResult;
import ru.practicum.ewm.request.dto.ParticipationRequestDto;

import java.util.List;

public interface RequestServiceInterface {

	ParticipationRequestDto create(Long userId, Long eventId);

	List<ParticipationRequestDto> getUserRequests(Long userId);

	List<ParticipationRequestDto> getEventRequests(Long userId, Long eventId);

	EventRequestStatusUpdateResult updateStatus(Long userId, Long eventId, EventRequestStatusUpdateRequest request);

	ParticipationRequestDto cancel(Long userId, Long requestId);
}
