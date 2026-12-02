package ru.practicum.ewm.event.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.practicum.ewm.event.model.Event;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface EventRepository extends JpaRepository<Event, Long> {

	@Query("""
			SELECT e FROM Event e
			JOIN FETCH e.category
			JOIN FETCH e.initiator
			WHERE e.id = :id
			""")
	Optional<Event> findFullById(@Param("id") Long id);

	@Query("""
			SELECT e FROM Event e
			JOIN FETCH e.category
			JOIN FETCH e.initiator
			WHERE e.id = :id AND e.initiator.id = :userId
			""")
	Optional<Event> findFullByIdAndInitiatorId(@Param("id") Long id, @Param("userId") Long userId);

	@Query("""
			SELECT e FROM Event e
			JOIN FETCH e.category
			JOIN FETCH e.initiator
			WHERE e.id IN :ids
			""")
	List<Event> findFullByIdIn(@Param("ids") Collection<Long> ids);

	@Query(value = """
			SELECT * FROM events
			WHERE initiator_id = :userId
			ORDER BY id
			LIMIT :size OFFSET :from
			""", nativeQuery = true)
	List<Event> findByInitiatorId(@Param("userId") Long userId,
								  @Param("from") Integer from,
								  @Param("size") Integer size);
}
