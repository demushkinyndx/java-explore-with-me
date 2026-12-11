package ru.practicum.ewm.stats;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import ru.practicum.dto.EndpointHitDto;
import ru.practicum.dto.ViewStatsDto;
import ru.practicum.stats.client.StatsClient;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class EventStats {

	private static final LocalDateTime START = LocalDateTime.of(2000, 1, 1, 0, 0);

	private final StatsClient statsClient;

	@Value("${spring.application.name}")
	private String app;

	public void hit(String uri, String ip) {
		EndpointHitDto hit = new EndpointHitDto();
		hit.setApp(app);
		hit.setUri(uri);
		hit.setIp(ip);
		hit.setTimestamp(LocalDateTime.now());
		try {
			statsClient.hit(hit);
		} catch (RuntimeException exception) {
			log.warn("Не удалось записать просмотр {}: {}", uri, exception.getMessage());
		}
	}

	public Map<Long, Long> views(Collection<Long> eventIds) {
		Map<Long, Long> views = new HashMap<>();
		if (eventIds.isEmpty()) {
			return views;
		}
		List<String> uris = eventIds.stream().map(id -> "/events/" + id).toList();
		try {
			List<ViewStatsDto> stats = statsClient.getStats(START, LocalDateTime.now(), uris, true);
			for (ViewStatsDto row : stats) {
				Long eventId = Long.parseLong(row.uri().substring("/events/".length()));
				views.put(eventId, row.hits());
			}
		} catch (RuntimeException exception) {
			log.warn("Не удалось прочитать просмотры: {}", exception.getMessage());
		}
		return views;
	}
}
