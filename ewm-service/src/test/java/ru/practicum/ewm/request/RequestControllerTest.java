package ru.practicum.ewm.request;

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
import ru.practicum.ewm.category.dto.NewCategoryDto;
import ru.practicum.ewm.event.dto.CreateEventRequest;
import ru.practicum.ewm.event.dto.LocationDto;
import ru.practicum.ewm.event.dto.UpdateEventAdmRequest;
import ru.practicum.ewm.event.model.AdmStateAction;
import ru.practicum.ewm.request.dto.EventRequestStatusUpdateRequest;
import ru.practicum.ewm.request.model.RequestStatusAction;
import ru.practicum.ewm.user.dto.CreateUserRequest;
import ru.practicum.stats.client.StatsClient;

import java.time.LocalDateTime;
import java.util.List;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("Заявки на участие")
class RequestControllerTest {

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
	@DisplayName("заявка ждет модерации, если лимит задан и премодерация включена")
	void create_shouldStayPending() throws Exception {
		long initiatorId = createUser("Маркус Зоргенфрей", "markus.zorgenfrey@transhumanism.inc");
		long requesterId = createUser("Маня", "manya@openbrain.inc");
		long categoryId = createCategory("Мистерии");
		long eventId = publishedEvent(initiatorId, categoryId, "Вынос Мозга", true, 5);

		this.mockMvc.perform(post("/users/{userId}/requests", requesterId).param("eventId", String.valueOf(eventId)))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.status", is("PENDING")))
				.andExpect(jsonPath("$.event", is((int) eventId)))
				.andExpect(jsonPath("$.requester", is((int) requesterId)))
				.andExpect(jsonPath("$.created").exists());
	}

	@Test
	@DisplayName("лимит 0 или выключенная премодерация сразу подтверждают заявку")
	void create_shouldAutoConfirm() throws Exception {
		long initiatorId = createUser("Маркус Зоргенфрей", "markus.zorgenfrey@transhumanism.inc");
		long manyaId = createUser("Маня", "manya@openbrain.inc");
		long lomasId = createUser("Ломас", "lomas@transhumanism.inc");
		long categoryId = createCategory("Гладиаторы");
		long openId = publishedEvent(initiatorId, categoryId, "Мускусная ночь", true, 0);
		long noModerationId = publishedEvent(initiatorId, categoryId, "Кобальтовый гейзер", false, 5);

		this.mockMvc.perform(post("/users/{userId}/requests", manyaId).param("eventId", String.valueOf(openId)))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.status", is("CONFIRMED")));
		this.mockMvc.perform(post("/users/{userId}/requests", lomasId).param("eventId", String.valueOf(noModerationId)))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.status", is("CONFIRMED")));
	}

	@Test
	@DisplayName("повтор, свое событие, черновик и заполненный лимит возвращают 409")
	void create_shouldRejectForbiddenCases() throws Exception {
		long initiatorId = createUser("Маркус Зоргенфрей", "markus.zorgenfrey@transhumanism.inc");
		long manyaId = createUser("Маня", "manya@openbrain.inc");
		long lomasId = createUser("Ломас", "lomas@transhumanism.inc");
		long categoryId = createCategory("Мистерии");
		long draftId = createEvent(initiatorId, categoryId, "Око Брамы", true, 5);
		long fullId = publishedEvent(initiatorId, categoryId, "Вынос Мозга", true, 1);

		this.mockMvc.perform(post("/users/{userId}/requests", initiatorId).param("eventId", String.valueOf(fullId)))
				.andExpect(status().isConflict());
		this.mockMvc.perform(post("/users/{userId}/requests", manyaId).param("eventId", String.valueOf(draftId)))
				.andExpect(status().isConflict());
		this.mockMvc.perform(post("/users/{userId}/requests", manyaId).param("eventId", String.valueOf(fullId)))
				.andExpect(status().isCreated());
		confirm(initiatorId, fullId, requestId(manyaId));
		this.mockMvc.perform(post("/users/{userId}/requests", manyaId).param("eventId", String.valueOf(fullId)))
				.andExpect(status().isConflict());
		this.mockMvc.perform(post("/users/{userId}/requests", lomasId).param("eventId", String.valueOf(fullId)))
				.andExpect(status().isConflict());
		this.mockMvc.perform(post("/users/{userId}/requests", manyaId).param("eventId", "99999"))
				.andExpect(status().isNotFound());
		this.mockMvc.perform(post("/users/{userId}/requests", 99999).param("eventId", String.valueOf(fullId)))
				.andExpect(status().isNotFound());
	}

	@Test
	@DisplayName("подтверждение добирает лимит и отклоняет остальные ожидающие заявки")
	void updateStatus_shouldConfirmUntilLimitAndRejectTheRest() throws Exception {
		long initiatorId = createUser("Маркус Зоргенфрей", "markus.zorgenfrey@transhumanism.inc");
		long manyaId = createUser("Маня", "manya@openbrain.inc");
		long lomasId = createUser("Ломас", "lomas@transhumanism.inc");
		long atonId = createUser("Атон Гольденштерн", "aton.goldenstern@transhumanism.inc");
		long categoryId = createCategory("Мистерии");
		long eventId = publishedEvent(initiatorId, categoryId, "Вынос Мозга", true, 1);
		this.mockMvc.perform(post("/users/{userId}/requests", manyaId).param("eventId", String.valueOf(eventId)))
				.andExpect(status().isCreated());
		this.mockMvc.perform(post("/users/{userId}/requests", lomasId).param("eventId", String.valueOf(eventId)))
				.andExpect(status().isCreated());
		this.mockMvc.perform(post("/users/{userId}/requests", atonId).param("eventId", String.valueOf(eventId)))
				.andExpect(status().isCreated());

		this.mockMvc.perform(patch("/users/{userId}/events/{eventId}/requests", initiatorId, eventId)
						.contentType(MediaType.APPLICATION_JSON)
						.content(json(new EventRequestStatusUpdateRequest(
								List.of(requestId(manyaId), requestId(lomasId)),
								RequestStatusAction.CONFIRMED))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.confirmedRequests", hasSize(1)))
				.andExpect(jsonPath("$.confirmedRequests[0].requester", is((int) manyaId)))
				.andExpect(jsonPath("$.rejectedRequests", hasSize(2)));

		this.mockMvc.perform(patch("/users/{userId}/events/{eventId}/requests", initiatorId, eventId)
						.contentType(MediaType.APPLICATION_JSON)
						.content(json(new EventRequestStatusUpdateRequest(
								List.of(requestId(lomasId)),
								RequestStatusAction.CONFIRMED))))
				.andExpect(status().isConflict());
		this.mockMvc.perform(get("/users/{userId}/requests", lomasId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].status", is("REJECTED")));
	}

	@Test
	@DisplayName("явный отказ переводит только переданные ожидающие заявки")
	void updateStatus_shouldRejectSelectedPending() throws Exception {
		long initiatorId = createUser("Маркус Зоргенфрей", "markus.zorgenfrey@transhumanism.inc");
		long manyaId = createUser("Маня", "manya@openbrain.inc");
		long lomasId = createUser("Ломас", "lomas@transhumanism.inc");
		long categoryId = createCategory("Мистерии");
		long eventId = publishedEvent(initiatorId, categoryId, "Вынос Мозга", true, 5);
		this.mockMvc.perform(post("/users/{userId}/requests", manyaId).param("eventId", String.valueOf(eventId)))
				.andExpect(status().isCreated());
		this.mockMvc.perform(post("/users/{userId}/requests", lomasId).param("eventId", String.valueOf(eventId)))
				.andExpect(status().isCreated());

		this.mockMvc.perform(patch("/users/{userId}/events/{eventId}/requests", initiatorId, eventId)
						.contentType(MediaType.APPLICATION_JSON)
						.content(json(new EventRequestStatusUpdateRequest(
								List.of(requestId(manyaId)),
								RequestStatusAction.REJECTED))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.confirmedRequests", hasSize(0)))
				.andExpect(jsonPath("$.rejectedRequests", hasSize(1)))
				.andExpect(jsonPath("$.rejectedRequests[0].status", is("REJECTED")));
		this.mockMvc.perform(get("/users/{userId}/requests", lomasId))
				.andExpect(jsonPath("$[0].status", is("PENDING")));
	}

	@Test
	@DisplayName("отмена подтвержденной заявки освобождает место")
	void cancel_shouldFreeConfirmedSlot() throws Exception {
		long initiatorId = createUser("Маркус Зоргенфрей", "markus.zorgenfrey@transhumanism.inc");
		long manyaId = createUser("Маня", "manya@openbrain.inc");
		long lomasId = createUser("Ломас", "lomas@transhumanism.inc");
		long categoryId = createCategory("Мистерии");
		long eventId = publishedEvent(initiatorId, categoryId, "Вынос Мозга", true, 1);
		long manyaRequestId = createRequest(manyaId, eventId);
		confirm(initiatorId, eventId, manyaRequestId);

		this.mockMvc.perform(get("/events/{id}", eventId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.confirmedRequests", is(1)));
		this.mockMvc.perform(get("/events").param("onlyAvailable", "true"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(0)));

		this.mockMvc.perform(patch("/users/{userId}/requests/{requestId}/cancel", manyaId, manyaRequestId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status", is("CANCELED")));
		this.mockMvc.perform(patch("/users/{userId}/requests/{requestId}/cancel", lomasId, manyaRequestId))
				.andExpect(status().isNotFound());
		this.mockMvc.perform(post("/users/{userId}/requests", manyaId).param("eventId", String.valueOf(eventId)))
				.andExpect(status().isConflict());
		this.mockMvc.perform(post("/users/{userId}/requests", lomasId).param("eventId", String.valueOf(eventId)))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.status", is("PENDING")));

		this.mockMvc.perform(get("/events/{id}", eventId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.confirmedRequests", is(0)));
		this.mockMvc.perform(get("/events").param("onlyAvailable", "true"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(1)))
				.andExpect(jsonPath("$[0].id", is((int) eventId)));
	}

	private long publishedEvent(long userId, long categoryId, String title, boolean moderation, int limit) throws Exception {
		long eventId = createEvent(userId, categoryId, title, moderation, limit);
		publish(eventId);
		return eventId;
	}

	private long createRequest(long userId, long eventId) throws Exception {
		String body = this.mockMvc.perform(post("/users/{userId}/requests", userId).param("eventId", String.valueOf(eventId)))
				.andExpect(status().isCreated())
				.andReturn()
				.getResponse()
				.getContentAsString();
		return objectMapper.readTree(body).get("id").asLong();
	}

	private long requestId(long userId) {
		return jdbcTemplate.queryForObject("SELECT id FROM requests WHERE requester_id = ?", Long.class, userId);
	}

	private void confirm(long userId, long eventId, long requestId) throws Exception {
		this.mockMvc.perform(patch("/users/{userId}/events/{eventId}/requests", userId, eventId)
						.contentType(MediaType.APPLICATION_JSON)
						.content(json(new EventRequestStatusUpdateRequest(
								List.of(requestId),
								RequestStatusAction.CONFIRMED))))
				.andExpect(status().isOk());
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

	private long createEvent(long userId, long categoryId, String title, boolean moderation, int limit) throws Exception {
		CreateEventRequest request = new CreateEventRequest();
		request.setAnnotation(ANNOTATION);
		request.setCategory(categoryId);
		request.setDescription(DESCRIPTION);
		request.setEventDate(LocalDateTime.now().plusDays(2));
		request.setLocation(new LocationDto(36.75F, -115.25F));
		request.setPaid(false);
		request.setParticipantLimit(limit);
		request.setRequestModeration(moderation);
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
