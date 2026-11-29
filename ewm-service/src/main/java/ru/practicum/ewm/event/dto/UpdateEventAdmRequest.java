package ru.practicum.ewm.event.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import ru.practicum.ewm.event.model.AdmStateAction;

@Getter
@Setter
@NoArgsConstructor
public class UpdateEventAdmRequest extends UpdateEventRequest {

	// состояние (статус) события
	private AdmStateAction stateAction;
}
