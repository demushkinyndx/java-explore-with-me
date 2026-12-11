package ru.practicum.ewm.exception;

import com.fasterxml.jackson.annotation.JsonFormat;
import ru.practicum.ewm.util.DateTimeFormatPatterns;

import java.time.LocalDateTime;
import java.util.List;

public record ApiError(List<String> errors,
						String message,
						String reason,
						String status,
						@JsonFormat(pattern = DateTimeFormatPatterns.DATE_TIME) LocalDateTime timestamp) {

	public ApiError {
		errors = errors == null ? List.of() : List.copyOf(errors);
	}
}
