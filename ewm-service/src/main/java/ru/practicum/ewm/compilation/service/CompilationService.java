package ru.practicum.ewm.compilation.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.ewm.compilation.dto.CompilationDto;
import ru.practicum.ewm.compilation.dto.CreateCompilationRequest;
import ru.practicum.ewm.compilation.dto.UpdateCompilationRequest;
import ru.practicum.ewm.compilation.mapper.CompilationMapper;
import ru.practicum.ewm.compilation.model.Compilation;
import ru.practicum.ewm.compilation.repository.CompilationRepository;
import ru.practicum.ewm.event.model.Event;
import ru.practicum.ewm.event.repository.EventRepository;
import ru.practicum.ewm.exception.BadRequestException;
import ru.practicum.ewm.exception.ConflictException;
import ru.practicum.ewm.exception.NotFoundException;
import ru.practicum.ewm.request.dto.ConfirmedRequestsCount;
import ru.practicum.ewm.request.repository.RequestRepository;
import ru.practicum.ewm.stats.EventStats;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CompilationService implements CompilationServiceInterface {

	private final CompilationRepository compilationRepository;
	private final EventRepository eventRepository;
	private final RequestRepository requestRepository;
	private final EventStats eventStats;

	@Override
	@Transactional
	public CompilationDto create(CreateCompilationRequest request) {
		Compilation compilation = new Compilation();
		compilation.setTitle(request.getTitle());
		compilation.setPinned(request.getPinned() == null ? Boolean.FALSE : request.getPinned());
		compilation.setEvents(loadEvents(request.getEvents()));
		return toDto(compilationRepository.save(compilation));
	}

	@Override
	@Transactional
	public void delete(Long compId) {
		if (!compilationRepository.existsById(compId)) {
			throw new NotFoundException("Подборка с id=" + compId + " не найдена");
		}
		compilationRepository.deleteById(compId);
	}

	@Override
	@Transactional
	public CompilationDto update(Long compId, UpdateCompilationRequest request) {
		Compilation compilation = getFull(compId);
		if (request.getTitle() != null) {
			compilation.setTitle(request.getTitle());
		}
		if (request.getPinned() != null) {
			compilation.setPinned(request.getPinned());
		}
		if (request.getEvents() != null) {
			compilation.setEvents(loadEvents(request.getEvents()));
		}
		return toDto(compilation);
	}

	@Override
	public List<CompilationDto> getCompilations(Boolean pinned, Integer from, Integer size) {
		List<Compilation> compilations;
		if (pinned == null) {
			compilations = compilationRepository.findPage(from, size);
		} else {
			compilations = compilationRepository.findPageByPinned(pinned, from, size);
		}
		return toDtos(compilations);
	}

	@Override
	public CompilationDto getCompilation(Long compId) {
		return toDto(getFull(compId));
	}

	private CompilationDto toDto(Compilation compilation) {
		return toDtos(List.of(compilation)).get(0);
	}

	private List<CompilationDto> toDtos(List<Compilation> compilations) {
		Set<Long> eventIds = new HashSet<>();
		for (Compilation compilation : compilations) {
			for (Event event : compilation.getEvents()) {
				eventIds.add(event.getId());
			}
		}
		Map<Long, Long> confirmed = new HashMap<>();
		if (!eventIds.isEmpty()) {
			for (ConfirmedRequestsCount row : requestRepository.countConfirmedByEventIds(eventIds)) {
				confirmed.put(row.eventId(), row.count());
			}
		}
		Map<Long, Long> views = eventStats.views(eventIds);
		return compilations.stream()
				.map(compilation -> CompilationMapper.toDto(compilation, confirmed, views))
				.toList();
	}

	private Set<Event> loadEvents(List<Long> eventIds) {
		if (eventIds == null || eventIds.isEmpty()) {
			return new HashSet<>();
		}
		Set<Long> uniqueIds = new HashSet<>(eventIds);
		if (uniqueIds.contains(null)) {
			throw new BadRequestException("Не указан id события");
		}
		List<Event> found = eventRepository.findAllById(uniqueIds);
		if (found.size() != uniqueIds.size()) {
			throw new ConflictException("Не все события из подборки найдены");
		}
		return new HashSet<>(found);
	}

	private Compilation getFull(Long compId) {
		return compilationRepository.findFullById(compId)
				.orElseThrow(() -> new NotFoundException("Подборка с id=" + compId + " не найдена"));
	}
}
