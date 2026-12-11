package ru.practicum.ewm.event.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import ru.practicum.ewm.event.model.UserStateAction;

@Getter
@Setter
@NoArgsConstructor
public class UpdateEventUserRequest extends UpdateEventRequest {

	// состояние (статус) события
	private UserStateAction stateAction;
}
