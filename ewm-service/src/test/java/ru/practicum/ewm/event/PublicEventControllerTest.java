package ru.practicum.ewm.event;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import ru.practicum.dto.EndpointHitDto;
import ru.practicum.dto.ViewStatsDto;
import ru.practicum.ewm.category.dto.NewCategoryDto;
import ru.practicum.ewm.event.dto.CreateEventRequest;
import ru.practicum.ewm.event.dto.LocationDto;
import ru.practicum.ewm.event.dto.UpdateEventAdmRequest;
import ru.practicum.ewm.event.model.AdmStateAction;
import ru.practicum.ewm.user.dto.CreateUserRequest;
import ru.practicum.stats.client.StatsClient;

import java.time.LocalDateTime;
import java.util.List;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("Публичные события")
class PublicEventControllerTest {

	private static final String ANNOTATION = "Вынос Мозга на колесе обозрения";
	private static final String DESCRIPTION = "Мозг Прекрасного везут в чемодане к фабрике жизнеобеспечения в Неваде";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@MockBean
	private StatsClient statsClient;

	@BeforeEach
	void clean() {
		jdbcTemplate.execute("DELETE FROM compilation_events");
		jdbcTemplate.execute("DELETE FROM compilations");
		jdbcTemplate.execute("DELETE FROM requests");
		jdbcTemplate.execute("DELETE FROM events");
		jdbcTemplate.execute("DELETE FROM users");
		jdbcTemplate.execute("DELETE FROM categories");
	}

	@Test
	@DisplayName("непубликованное событие скрыто, опубликованное видно")
	void getEvents_shouldReturnOnlyPublished() throws Exception {
		long userId = createUser("Маркус Зоргенфрей", "markus.zorgenfrey@transhumanism.inc");
		long categoryId = createCategory("Мистерии");
		long eventId = createEvent(userId, categoryId, "Вынос Мозга", LocalDateTime.now().plusDays(2), false, 0);

		this.mockMvc.perform(get("/events"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(0)));
		this.mockMvc.perform(get("/events/{id}", eventId))
				.andExpect(status().isNotFound());

		publish(eventId);
		when(statsClient.getStats(any(), any(), anyList(), eq(true)))
				.thenReturn(List.of(new ViewStatsDto("ewm-main-service", "/events/" + eventId, 4L)));

		this.mockMvc.perform(get("/events"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(1)))
				.andExpect(jsonPath("$[0].id", is((int) eventId)))
				.andExpect(jsonPath("$[0].views", is(4)))
				.andExpect(jsonPath("$[0].confirmedRequests", is(0)));
		this.mockMvc.perform(get("/events/{id}", eventId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.state", is("PUBLISHED")))
				.andExpect(jsonPath("$.views", is(4)));

		verify(statsClient, times(2)).hit(argThat(hit ->
				"/events".equals(hit.getUri()) && "ewm-main-service".equals(hit.getApp())));
		verify(statsClient, times(2)).hit(argThat(hit -> ("/events/" + eventId).equals(hit.getUri())));
	}

	@Test
	@DisplayName("повторное открытие карточки берёт выросшее число просмотров, список его не увеличивает")
	void getEvent_shouldReadViewsOfCardOnly() throws Exception {
		long userId = createUser("Маркус Зоргенфрей", "markus.zorgenfrey@transhumanism.inc");
		long categoryId = createCategory("Мистерии");
		long eventId = createEvent(userId, categoryId, "Вынос Мозга", LocalDateTime.now().plusDays(2), false, 0);
		publish(eventId);
		when(statsClient.getStats(any(), any(), argThat(uris -> uris.contains("/events/" + eventId)), eq(true)))
				.thenReturn(List.of(new ViewStatsDto("ewm-main-service", "/events/" + eventId, 1L)))
				.thenReturn(List.of(new ViewStatsDto("ewm-main-service", "/events/" + eventId, 2L)))
				.thenReturn(List.of(new ViewStatsDto("ewm-main-service", "/events/" + eventId, 2L)));

		this.mockMvc.perform(get("/events/{id}", eventId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.views", is(1)));
		this.mockMvc.perform(get("/events/{id}", eventId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.views", is(2)));
		this.mockMvc.perform(get("/events"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].views", is(2)));

		verify(statsClient, times(2)).hit(argThat((EndpointHitDto hit) -> ("/events/" + eventId).equals(hit.getUri())));
		verify(statsClient).hit(argThat((EndpointHitDto hit) -> "/events".equals(hit.getUri())));
	}

	@Test
	@DisplayName("onlyAvailable оставляет события без лимита и с незаполненным лимитом")
	void getEvents_shouldKeepAvailableEvents() throws Exception {
		long initiatorId = createUser("Маркус Зоргенфрей", "markus.zorgenfrey@transhumanism.inc");
		long requesterId = createUser("Маня", "manya@openbrain.inc");
		long categoryId = createCategory("Мистерии");
		long fullId = createEvent(initiatorId, categoryId, "Вынос Мозга", LocalDateTime.now().plusDays(2), false, 1);
		long openId = createEvent(initiatorId, categoryId, "Мускусная ночь", LocalDateTime.now().plusDays(3), true, 0);
		publish(fullId);
		publish(openId);
		jdbcTemplate.update("""
				INSERT INTO requests (event_id, requester_id, status, created)
				VALUES (?, ?, 'CONFIRMED', ?)
				""", fullId, requesterId, LocalDateTime.now());

		this.mockMvc.perform(get("/events").param("onlyAvailable", "true"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(1)))
				.andExpect(jsonPath("$[0].id", is((int) openId)));
		this.mockMvc.perform(get("/events/{id}", fullId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.confirmedRequests", is(1)));
	}

	@Test
	@DisplayName("сортировка по дате применяет from/size как смещение, по просмотрам — по убыванию")
	void getEvents_shouldSortAndPage() throws Exception {
		long userId = createUser("Маркус Зоргенфрей", "markus.zorgenfrey@transhumanism.inc");
		long categoryId = createCategory("Мистерии");
		long firstId = createEvent(userId, categoryId, "Мускусная ночь", LocalDateTime.now().plusDays(2), false, 0);
		long secondId = createEvent(userId, categoryId, "Кобальтовый гейзер", LocalDateTime.now().plusDays(3), false, 0);
		long thirdId = createEvent(userId, categoryId, "Око Брамы", LocalDateTime.now().plusDays(4), false, 0);
		publish(firstId);
		publish(secondId);
		publish(thirdId);
		when(statsClient.getStats(any(), any(), anyList(), eq(true)))
				.thenReturn(List.of(new ViewStatsDto("ewm-main-service", "/events/" + thirdId, 9L)));

		this.mockMvc.perform(get("/events")
						.param("sort", "EVENT_DATE")
						.param("from", "1")
						.param("size", "1"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(1)))
				.andExpect(jsonPath("$[0].id", is((int) secondId)));
		this.mockMvc.perform(get("/events").param("sort", "VIEWS"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].id", is((int) thirdId)))
				.andExpect(jsonPath("$[0].views", is(9)));
	}

	private long createUser(String name, String email) throws Exception {
		String body = this.mockMvc.perform(post("/admin/users")
						.contentType(MediaType.APPLICATION_JSON)
						.content(json(new CreateUserRequest(email, name))))
				.andExpect(status().isCreated())
				.andReturn()
				.getResponse()
				.getContentAsString();
		return objectMapper.readTree(body).get("id").asLong();
	}

	private long createCategory(String name) throws Exception {
		String body = this.mockMvc.perform(post("/admin/categories")
						.contentType(MediaType.APPLICATION_JSON)
						.content(json(new NewCategoryDto(name))))
				.andExpect(status().isCreated())
				.andReturn()
				.getResponse()
				.getContentAsString();
		return objectMapper.readTree(body).get("id").asLong();
	}

	private long createEvent(long userId, long categoryId, String title, LocalDateTime eventDate,
							 boolean paid, int participantLimit) throws Exception {
		CreateEventRequest request = new CreateEventRequest();
		request.setAnnotation(ANNOTATION);
		request.setCategory(categoryId);
		request.setDescription(DESCRIPTION);
		request.setEventDate(eventDate);
		request.setLocation(new LocationDto(36.75F, -115.25F));
		request.setPaid(paid);
		request.setParticipantLimit(participantLimit);
		request.setTitle(title);
		String body = this.mockMvc.perform(post("/users/{userId}/events", userId)
						.contentType(MediaType.APPLICATION_JSON)
						.content(json(request)))
				.andExpect(status().isCreated())
				.andReturn()
				.getResponse()
				.getContentAsString();
		return objectMapper.readTree(body).get("id").asLong();
	}

	private void publish(long eventId) throws Exception {
		this.mockMvc.perform(patch("/admin/events/{eventId}", eventId)
						.contentType(MediaType.APPLICATION_JSON)
						.content(json(publishRequest())))
				.andExpect(status().isOk());
	}

	private UpdateEventAdmRequest publishRequest() {
		UpdateEventAdmRequest request = new UpdateEventAdmRequest();
		request.setStateAction(AdmStateAction.PUBLISH_EVENT);
		return request;
	}

	private String json(Object value) throws Exception {
		return objectMapper.writeValueAsString(value);
	}
}
