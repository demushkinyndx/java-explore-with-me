package ru.practicum.ewm.event.mapper;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import ru.practicum.ewm.category.mapper.CategoryMapper;
import ru.practicum.ewm.event.dto.EventFullDto;
import ru.practicum.ewm.event.dto.EventShortDto;
import ru.practicum.ewm.event.dto.LocationDto;
import ru.practicum.ewm.event.model.Event;
import ru.practicum.ewm.event.model.Location;
import ru.practicum.ewm.user.dto.UserShortDto;
import ru.practicum.ewm.user.model.User;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class EventMapper {

	private static UserShortDto toUser(User user) {
		UserShortDto dto = new UserShortDto();
		dto.setId(user.getId());
		dto.setName(user.getName());
		return dto;
	}

	private static LocationDto toLocation(Location location) {
		LocationDto dto = new LocationDto();
		dto.setLat(location.getLat());
		dto.setLon(location.getLon());
		return dto;
	}

	public static EventShortDto toShort(Event event) {
		return toShort(event, 0L, 0L);
	}

	public static EventShortDto toShort(Event event, Long confirmedRequests, Long views) {
		return EventShortDto.builder()
				.annotation(event.getAnnotation())
				.category(CategoryMapper.toDto(event.getCategory()))
				.confirmedRequests(confirmedRequests)
				.eventDate(event.getEventDate())
				.id(event.getId())
				.initiator(toUser(event.getInitiator()))
				.paid(event.getPaid())
				.title(event.getTitle())
				.views(views)
				.build();
	}

	public static EventFullDto toFull(Event event) {
		return toFull(event, 0L, 0L);
	}

	public static EventFullDto toFull(Event event, Long confirmedRequests, Long views) {
		return EventFullDto.builder()
				.annotation(event.getAnnotation())
				.category(CategoryMapper.toDto(event.getCategory()))
				.confirmedRequests(confirmedRequests)
				.createdOn(event.getCreatedOn())
				.description(event.getDescription())
				.eventDate(event.getEventDate())
				.id(event.getId())
				.initiator(toUser(event.getInitiator()))
				.location(toLocation(event.getLocation()))
				.paid(event.getPaid())
				.participantLimit(event.getParticipantLimit())
				.publishedOn(event.getPublishedOn())
				.requestModeration(event.getRequestModeration())
				.state(event.getState())
				.title(event.getTitle())
				.views(views)
				.build();
	}
}
