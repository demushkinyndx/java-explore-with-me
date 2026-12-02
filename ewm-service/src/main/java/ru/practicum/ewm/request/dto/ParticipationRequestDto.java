package ru.practicum.ewm.request.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ru.practicum.ewm.request.model.RequestStatus;
import ru.practicum.ewm.util.DateTimeFormatPatterns;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ParticipationRequestDto {

	@JsonFormat(pattern = DateTimeFormatPatterns.DATE_TIME)
	private LocalDateTime created;

	private Long event;

	private Long id;

	private Long requester;

	private RequestStatus status;
}
