package ru.practicum.ewm.request.repository;

import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
@RequiredArgsConstructor
public class ConfirmedRequestRepository {

	private final EntityManager entityManager;

	public Map<Long, Long> countByEventIds(Collection<Long> eventIds) {
		if (eventIds == null || eventIds.isEmpty()) {
			return Map.of();
		}
		@SuppressWarnings("unchecked")
		List<Object[]> rows = entityManager.createNativeQuery("""
						SELECT event_id, COUNT(*)
						FROM requests
						WHERE status = 'CONFIRMED' AND event_id IN (:eventIds)
						GROUP BY event_id
						""")
				.setParameter("eventIds", eventIds)
				.getResultList();
		Map<Long, Long> counts = new HashMap<>();
		for (Object[] row : rows) {
			counts.put(((Number) row[0]).longValue(), ((Number) row[1]).longValue());
		}
		return counts;
	}
}
