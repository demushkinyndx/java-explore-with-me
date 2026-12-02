package ru.practicum.ewm.event.repository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import ru.practicum.ewm.event.model.Event;
import ru.practicum.ewm.event.model.EventState;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Repository
@RequiredArgsConstructor
public class EventSearchRepository {

	private final EntityManager entityManager;

	public List<Event> search(List<Long> users,
							  List<EventState> states,
							  List<Long> categories,
							  LocalDateTime rangeStart,
							  LocalDateTime rangeEnd,
							  Integer from,
							  Integer size) {
		CriteriaBuilder builder = entityManager.getCriteriaBuilder();
		CriteriaQuery<Event> query = builder.createQuery(Event.class);
		Root<Event> root = query.from(Event.class);
		root.fetch("category", JoinType.INNER);
		root.fetch("initiator", JoinType.INNER);

		List<Predicate> predicates = new ArrayList<>();
		if (users != null && !users.isEmpty()) {
			predicates.add(root.get("initiator").get("id").in(users));
		}
		if (states != null && !states.isEmpty()) {
			predicates.add(root.get("state").in(states));
		}
		if (categories != null && !categories.isEmpty()) {
			predicates.add(root.get("category").get("id").in(categories));
		}
		if (rangeStart != null) {
			predicates.add(builder.greaterThanOrEqualTo(root.get("eventDate"), rangeStart));
		}
		if (rangeEnd != null) {
			predicates.add(builder.lessThanOrEqualTo(root.get("eventDate"), rangeEnd));
		}
		if (!predicates.isEmpty()) {
			query.where(predicates.toArray(Predicate[]::new));
		}
		query.select(root).distinct(true).orderBy(builder.asc(root.get("id")));

		return entityManager.createQuery(query)
				.setFirstResult(from)
				.setMaxResults(size)
				.getResultList();
	}

	public List<Event> findPublished(String text,
									 List<Long> categories,
									 Boolean paid,
									 LocalDateTime rangeStart,
									 LocalDateTime rangeEnd,
									 boolean onlyFuture,
									 LocalDateTime now) {
		CriteriaBuilder builder = entityManager.getCriteriaBuilder();
		CriteriaQuery<Event> query = builder.createQuery(Event.class);
		Root<Event> root = query.from(Event.class);
		root.fetch("category", JoinType.INNER);
		root.fetch("initiator", JoinType.INNER);

		List<Predicate> predicates = new ArrayList<>();
		predicates.add(builder.equal(root.get("state"), EventState.PUBLISHED));
		if (text != null && !text.isBlank()) {
			String pattern = "%" + text.toLowerCase() + "%";
			predicates.add(builder.or(
					builder.like(builder.lower(root.get("annotation")), pattern),
					builder.like(builder.lower(root.get("description")), pattern)
			));
		}
		if (categories != null && !categories.isEmpty()) {
			predicates.add(root.get("category").get("id").in(categories));
		}
		if (paid != null) {
			predicates.add(builder.equal(root.get("paid"), paid));
		}
		if (rangeStart != null) {
			predicates.add(builder.greaterThanOrEqualTo(root.get("eventDate"), rangeStart));
		}
		if (rangeEnd != null) {
			predicates.add(builder.lessThanOrEqualTo(root.get("eventDate"), rangeEnd));
		}
		if (onlyFuture) {
			predicates.add(builder.greaterThan(root.get("eventDate"), now));
		}
		query.select(root).distinct(true).where(predicates.toArray(Predicate[]::new));

		return entityManager.createQuery(query).getResultList();
	}
}
