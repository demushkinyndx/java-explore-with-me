package ru.practicum.ewm.stats;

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
public class EventStats {

	private static final LocalDateTime START = LocalDateTime.of(2000, 1, 1, 0, 0);

	private final StatsClient statsClient;
	private final String app;

	public EventStats(StatsClient statsClient,
					  @Value("${spring.application.name}") String app) {
		this.statsClient = statsClient;
		this.app = app;
	}

	public void hit(String uri, String ip) {
		try {
			EndpointHitDto hit = new EndpointHitDto();
			hit.setApp(app);
			hit.setUri(uri);
			hit.setIp(ip);
			hit.setTimestamp(LocalDateTime.now());
			statsClient.hit(hit);
		} catch (RuntimeException exception) {
			log.warn("Не удалось записать просмотр {}: {}", uri, exception.getMessage());
		}
	}

	public Map<Long, Long> views(Collection<Long> eventIds) {
		if (eventIds == null || eventIds.isEmpty()) {
			return Map.of();
		}
		List<String> uris = eventIds.stream().map(id -> "/events/" + id).toList();
		try {
			List<ViewStatsDto> stats = statsClient.getStats(
					START, LocalDateTime.now().plusSeconds(1), uris, false);
			if (stats == null) {
				return Map.of();
			}
			Map<Long, Long> views = new HashMap<>();
			for (ViewStatsDto row : stats) {
				Long eventId = eventId(row.uri());
				if (eventId != null && row.hits() != null) {
					views.put(eventId, row.hits());
				}
			}
			return views;
		} catch (RuntimeException exception) {
			log.warn("Не удалось прочитать просмотры: {}", exception.getMessage());
			return Map.of();
		}
	}

	private Long eventId(String uri) {
		if (uri == null || !uri.startsWith("/events/")) {
			return null;
		}
		try {
			return Long.valueOf(uri.substring("/events/".length()));
		} catch (NumberFormatException exception) {
			return null;
		}
	}
}
