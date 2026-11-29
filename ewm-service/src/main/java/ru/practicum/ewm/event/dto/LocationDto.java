package ru.practicum.ewm.event.dto;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LocationDto {

	@NotNull(message = "не должно быть пустым")
	private Float lat;

	@NotNull(message = "не должно быть пустым")
	private Float lon;
}
