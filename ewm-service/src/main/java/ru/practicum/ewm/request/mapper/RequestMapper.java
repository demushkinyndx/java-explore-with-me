package ru.practicum.ewm.request.mapper;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import ru.practicum.ewm.request.dto.ParticipationRequestDto;
import ru.practicum.ewm.request.model.ParticipationRequest;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class RequestMapper {

	public static ParticipationRequestDto toDto(ParticipationRequest request) {
		ParticipationRequestDto dto = new ParticipationRequestDto();
		dto.setCreated(request.getCreated());
		dto.setEvent(request.getEvent().getId());
		dto.setId(request.getId());
		dto.setRequester(request.getRequester().getId());
		dto.setStatus(request.getStatus());
		return dto;
	}
}
