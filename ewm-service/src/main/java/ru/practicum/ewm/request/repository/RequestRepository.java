package ru.practicum.ewm.request.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.practicum.ewm.request.model.ParticipationRequest;
import ru.practicum.ewm.request.model.RequestStatus;

import java.util.List;
import java.util.Optional;

public interface RequestRepository extends JpaRepository<ParticipationRequest, Long> {

	boolean existsByEventIdAndRequesterId(Long eventId, Long requesterId);

	List<ParticipationRequest> findByRequesterIdOrderByIdAsc(Long requesterId);

	List<ParticipationRequest> findByEventIdOrderByIdAsc(Long eventId);

	List<ParticipationRequest> findByEventIdAndStatus(Long eventId, RequestStatus status);

	Optional<ParticipationRequest> findByIdAndEventId(Long id, Long eventId);

	Optional<ParticipationRequest> findByIdAndRequesterId(Long id, Long requesterId);

	long countByEventIdAndStatus(Long eventId, RequestStatus status);
}
