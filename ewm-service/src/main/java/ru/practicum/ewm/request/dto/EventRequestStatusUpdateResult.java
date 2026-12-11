package ru.practicum.ewm.request.dto;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
public class EventRequestStatusUpdateResult {

	private List<ParticipationRequestDto> confirmedRequests;

	private List<ParticipationRequestDto> rejectedRequests;
}
