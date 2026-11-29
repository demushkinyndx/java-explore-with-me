package ru.practicum.ewm.event;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import ru.practicum.ewm.category.dto.NewCategoryDto;
import ru.practicum.ewm.event.dto.LocationDto;
import ru.practicum.ewm.event.dto.CreateEventRequest;
import ru.practicum.ewm.event.dto.UpdateEventAdmRequest;
import ru.practicum.ewm.event.dto.UpdateEventUserRequest;
import ru.practicum.ewm.event.model.AdmStateAction;
import ru.practicum.ewm.event.model.UserStateAction;
import ru.practicum.ewm.user.dto.CreateUserRequest;
import ru.practicum.ewm.util.DateTimeFormatPatterns;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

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
@DisplayName("События")
class EventControllerTest {

	private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern(DateTimeFormatPatterns.DATE_TIME);
	private static final String ANNOTATION = "Вынос Мозга на колесе обозрения";
	private static final String DESCRIPTION = "Мозг Прекрасного везут в чемодане к фабрике жизнеобеспечения в Неваде";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Autowired
	private JdbcTemplate jdbcTemplate;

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
	@DisplayName("отрицательный лимит участников при создании возвращает 400")
	void create_whenParticipantLimitNegative_returnsBadRequest() throws Exception {
		long userId = createUser("Маркус Зоргенфрей", "markus.zorgenfrey@transhumanism.inc");
		long categoryId = createCategory("Мистерии");
		CreateEventRequest request = newEvent(categoryId, LocalDateTime.now().plusDays(2));
		request.setParticipantLimit(-6);

		this.mockMvc.perform(post("/users/{userId}/events", userId)
						.contentType(MediaType.APPLICATION_JSON)
						.content(json(request)))
				.andExpect(status().isBadRequest());
		this.mockMvc.perform(get("/users/{userId}/events", userId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(0)));
	}


	@Test
	@DisplayName("опубликованное событие пользователь изменить не может")
	void updateByUser_whenPublished_returnsConflict() throws Exception {
		long userId = createUser("Маркус Зоргенфрей", "markus.zorgenfrey@transhumanism.inc");
		long categoryId = createCategory("Мистерии");
		long eventId = createEvent(userId, categoryId);
		publish(eventId);

		UpdateEventUserRequest request = new UpdateEventUserRequest();
		request.setTitle("Око Брамы");
		this.mockMvc.perform(patch("/users/{userId}/events/{eventId}", userId, eventId)
						.contentType(MediaType.APPLICATION_JSON)
						.content(json(request)))
				.andExpect(status().isConflict());
	}

	@Test
	@DisplayName("админский поиск возвращает число подтверждённых заявок")
	void search_shouldReturnConfirmedRequests() throws Exception {
		long initiatorId = createUser("Маркус Зоргенфрей", "markus.zorgenfrey@transhumanism.inc");
		long requesterId = createUser("Маня", "manya@openbrain.inc");
		long categoryId = createCategory("Мистерии");
		long eventId = createEvent(initiatorId, categoryId);
		publish(eventId);
		jdbcTemplate.update("""
				INSERT INTO requests (event_id, requester_id, status, created)
				VALUES (?, ?, 'CONFIRMED', ?)
				""", eventId, requesterId, LocalDateTime.now());

		this.mockMvc.perform(get("/admin/events")
						.param("users", String.valueOf(initiatorId))
						.param("states", "PUBLISHED")
						.param("categories", String.valueOf(categoryId))
						.param("rangeStart", "2022-01-06 13:30:38")
						.param("rangeEnd", "2097-09-06 13:30:38"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(1)))
				.andExpect(jsonPath("$[0].id", is((int) eventId)))
				.andExpect(jsonPath("$[0].confirmedRequests", is(1)));
	}

	@Test
	@DisplayName("публикация отменённого события возвращает 409")
	void updateByAdmin_whenNotPending_returnsConflict() throws Exception {
		long userId = createUser("Маркус Зоргенфрей", "markus.zorgenfrey@transhumanism.inc");
		long categoryId = createCategory("Мистерии");
		long eventId = createEvent(userId, categoryId);
		UpdateEventUserRequest cancel = new UpdateEventUserRequest();
		cancel.setStateAction(UserStateAction.CANCEL_REVIEW);
		this.mockMvc.perform(patch("/users/{userId}/events/{eventId}", userId, eventId)
						.contentType(MediaType.APPLICATION_JSON)
						.content(json(cancel)))
				.andExpect(status().isOk());

		this.mockMvc.perform(patch("/admin/events/{eventId}", eventId)
						.contentType(MediaType.APPLICATION_JSON)
						.content(json(adminAction(AdmStateAction.PUBLISH_EVENT))))
				.andExpect(status().isConflict());
	}


	@Test
	@DisplayName("дата раньше чем через час от публикации возвращает 400")
	void updateByAdmin_whenDateTooSoon_returnsBadRequest() throws Exception {
		long userId = createUser("Маркус Зоргенфрей", "markus.zorgenfrey@transhumanism.inc");
		long categoryId = createCategory("Мистерии");
		long eventId = createEvent(userId, categoryId);

		UpdateEventAdmRequest request = new UpdateEventAdmRequest();
		request.setEventDate(LocalDateTime.now().plusMinutes(30));
		request.setStateAction(AdmStateAction.PUBLISH_EVENT);
		this.mockMvc.perform(patch("/admin/events/{eventId}", eventId)
						.contentType(MediaType.APPLICATION_JSON)
						.content(json(request)))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status", is("BAD_REQUEST")));
		this.mockMvc.perform(get("/users/{userId}/events/{eventId}", userId, eventId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.state", is("PENDING")));
	}

	@Test
	@DisplayName("отклонить опубликованное событие нельзя")
	void updateByAdmin_whenRejectPublished_returnsConflict() throws Exception {
		long userId = createUser("Маркус Зоргенфрей", "markus.zorgenfrey@transhumanism.inc");
		long categoryId = createCategory("Мистерии");
		long eventId = createEvent(userId, categoryId);
		publish(eventId);

		this.mockMvc.perform(patch("/admin/events/{eventId}", eventId)
						.contentType(MediaType.APPLICATION_JSON)
						.content(json(adminAction(AdmStateAction.REJECT_EVENT))))
				.andExpect(status().isConflict());
	}

	@Test
	@DisplayName("короткая аннотация в админской правке возвращает 400 и не меняет событие")
	void updateByAdmin_whenAnnotationShort_returnsBadRequest() throws Exception {
		long userId = createUser("Маркус Зоргенфрей", "markus.zorgenfrey@transhumanism.inc");
		long categoryId = createCategory("Мистерии");
		long eventId = createEvent(userId, categoryId);

		UpdateEventAdmRequest request = new UpdateEventAdmRequest();
		request.setAnnotation("Банка");
		this.mockMvc.perform(patch("/admin/events/{eventId}", eventId)
						.contentType(MediaType.APPLICATION_JSON)
						.content(json(request)))
				.andExpect(status().isBadRequest());
		this.mockMvc.perform(get("/users/{userId}/events/{eventId}", userId, eventId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.annotation", is(ANNOTATION)));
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

	private long createEvent(long userId, long categoryId) throws Exception {
		return createEvent(userId, categoryId, "Вынос Мозга");
	}

	private long createEvent(long userId, long categoryId, String title) throws Exception {
		CreateEventRequest request = newEvent(categoryId, LocalDateTime.now().plusDays(2));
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
						.content(json(adminAction(AdmStateAction.PUBLISH_EVENT))))
				.andExpect(status().isOk());
	}

	private UpdateEventAdmRequest adminAction(AdmStateAction action) {
		UpdateEventAdmRequest request = new UpdateEventAdmRequest();
		request.setStateAction(action);
		return request;
	}

	private CreateEventRequest newEvent(Long categoryId, LocalDateTime eventDate) {
		CreateEventRequest request = new CreateEventRequest();
		request.setAnnotation(ANNOTATION);
		request.setCategory(categoryId);
		request.setDescription(DESCRIPTION);
		request.setEventDate(eventDate);
		request.setLocation(new LocationDto(36.75F, -115.25F));
		request.setTitle("Вынос Мозга");
		return request;
	}

	private String json(Object value) throws Exception {
		return objectMapper.writeValueAsString(value);
	}
}
