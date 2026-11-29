package ru.practicum.ewm.compilation;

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
import ru.practicum.dto.ViewStatsDto;
import ru.practicum.ewm.category.dto.NewCategoryDto;
import ru.practicum.ewm.compilation.dto.CreateCompilationRequest;
import ru.practicum.ewm.compilation.dto.UpdateCompilationRequest;
import ru.practicum.ewm.event.dto.CreateEventRequest;
import ru.practicum.ewm.event.dto.LocationDto;
import ru.practicum.ewm.user.dto.CreateUserRequest;
import ru.practicum.stats.client.StatsClient;

import java.time.LocalDateTime;
import java.util.List;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("Подборки")
class CompilationControllerTest {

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
	@DisplayName("события подборки кратко")
	void create_shouldReturnEventShortWithViewsAndConfirmed() throws Exception {
		long initiatorId = createUser("Маркус Зоргенфрей", "markus.zorgenfrey@transhumanism.inc");
		long requesterId = createUser("Маня", "manya@openbrain.inc");
		long categoryId = createCategory("Мистерии");
		long firstId = createEvent(initiatorId, categoryId, "Вынос Мозга");
		long secondId = createEvent(initiatorId, categoryId, "Мускусная ночь");
		jdbcTemplate.update("""
				INSERT INTO requests (event_id, requester_id, status, created)
				VALUES (?, ?, 'CONFIRMED', ?)
				""", firstId, requesterId, LocalDateTime.now());
		when(statsClient.getStats(any(), any(), anyList(), eq(true)))
				.thenReturn(List.of(new ViewStatsDto("ewm-main-service", "/events/" + firstId, 7L)));

		mockMvc.perform(post("/admin/compilations")
						.contentType(MediaType.APPLICATION_JSON)
						.content(json(compilation("Зрелища Элевсина", true, List.of(firstId, secondId)))))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.pinned", is(true)))
				.andExpect(jsonPath("$.events", hasSize(2)))
				.andExpect(jsonPath("$.events[0].id", is((int) firstId)))
				.andExpect(jsonPath("$.events[0].title", is("Вынос Мозга")))
				.andExpect(jsonPath("$.events[0].confirmedRequests", is(1)))
				.andExpect(jsonPath("$.events[0].views", is(7)))
				.andExpect(jsonPath("$.events[1].id", is((int) secondId)))
				.andExpect(jsonPath("$.events[1].confirmedRequests", is(0)))
				.andExpect(jsonPath("$.events[1].views", is(0)));
		verify(statsClient, never()).hit(any());
	}

	@Test
	@DisplayName("несуществующее событие и пустой заголовок не создают подборку")
	void create_shouldRejectUnknownEventAndBlankTitle() throws Exception {
		mockMvc.perform(post("/admin/compilations")
						.contentType(MediaType.APPLICATION_JSON)
						.content(json(compilation("Зрелища Элевсина", false, List.of(999L)))))
				.andExpect(status().isConflict());
		CreateCompilationRequest blank = compilation(" ", false, null);
		mockMvc.perform(post("/admin/compilations")
						.contentType(MediaType.APPLICATION_JSON)
						.content(json(blank)))
				.andExpect(status().isBadRequest());
		mockMvc.perform(post("/admin/compilations")
						.contentType(MediaType.APPLICATION_JSON)
						.content(json(compilation("Зрелища Элевсина Зрелища Элевсина Зрелища Элевсина!", false, null))))
				.andExpect(status().isBadRequest());
	}

	@Test
	@DisplayName("обновление меняет только переданные поля")
	void update_shouldReplaceEventsAndKeepOmittedFields() throws Exception {
		long userId = createUser("Маркус Зоргенфрей", "markus.zorgenfrey@transhumanism.inc");
		long categoryId = createCategory("Гладиаторы");
		long firstId = createEvent(userId, categoryId, "Вынос Мозга");
		long secondId = createEvent(userId, categoryId, "Мускусная ночь");
		long compId = createCompilation("Зрелища Элевсина", false, List.of(firstId));

		UpdateCompilationRequest titleOnly = new UpdateCompilationRequest();
		titleOnly.setTitle("Ночь в Неваде");
		mockMvc.perform(patch("/admin/compilations/{compId}", compId)
						.contentType(MediaType.APPLICATION_JSON)
						.content(json(titleOnly)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.title", is("Ночь в Неваде")))
				.andExpect(jsonPath("$.pinned", is(false)))
				.andExpect(jsonPath("$.events", hasSize(1)))
				.andExpect(jsonPath("$.events[0].id", is((int) firstId)));

		UpdateCompilationRequest replacement = new UpdateCompilationRequest();
		replacement.setPinned(true);
		replacement.setEvents(List.of(secondId));
		mockMvc.perform(patch("/admin/compilations/{compId}", compId)
						.contentType(MediaType.APPLICATION_JSON)
						.content(json(replacement)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.title", is("Ночь в Неваде")))
				.andExpect(jsonPath("$.pinned", is(true)))
				.andExpect(jsonPath("$.events", hasSize(1)))
				.andExpect(jsonPath("$.events[0].id", is((int) secondId)));

		UpdateCompilationRequest clear = new UpdateCompilationRequest();
		clear.setEvents(List.of());
		mockMvc.perform(patch("/admin/compilations/{compId}", compId)
						.contentType(MediaType.APPLICATION_JSON)
						.content(json(clear)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.events", hasSize(0)));
		mockMvc.perform(patch("/admin/compilations/{compId}", 999)
						.contentType(MediaType.APPLICATION_JSON)
						.content(json(titleOnly)))
				.andExpect(status().isNotFound());
		UpdateCompilationRequest missingEvent = new UpdateCompilationRequest();
		missingEvent.setEvents(List.of(999L));
		mockMvc.perform(patch("/admin/compilations/{compId}", compId)
						.contentType(MediaType.APPLICATION_JSON)
						.content(json(missingEvent)))
				.andExpect(status().isConflict());
	}


	private long createCompilation(String title, boolean pinned, List<Long> events) throws Exception {
		String body = mockMvc.perform(post("/admin/compilations")
						.contentType(MediaType.APPLICATION_JSON)
						.content(json(compilation(title, pinned, events))))
				.andExpect(status().isCreated())
				.andReturn()
				.getResponse()
				.getContentAsString();
		return objectMapper.readTree(body).get("id").asLong();
	}

	private CreateCompilationRequest compilation(String title, Boolean pinned, List<Long> events) {
		CreateCompilationRequest request = new CreateCompilationRequest();
		request.setTitle(title);
		request.setPinned(pinned);
		request.setEvents(events);
		return request;
	}

	private long createUser(String name, String email) throws Exception {
		String body = mockMvc.perform(post("/admin/users")
						.contentType(MediaType.APPLICATION_JSON)
						.content(json(new CreateUserRequest(email, name))))
				.andExpect(status().isCreated())
				.andReturn()
				.getResponse()
				.getContentAsString();
		return objectMapper.readTree(body).get("id").asLong();
	}

	private long createCategory(String name) throws Exception {
		String body = mockMvc.perform(post("/admin/categories")
						.contentType(MediaType.APPLICATION_JSON)
						.content(json(new NewCategoryDto(name))))
				.andExpect(status().isCreated())
				.andReturn()
				.getResponse()
				.getContentAsString();
		return objectMapper.readTree(body).get("id").asLong();
	}

	private long createEvent(long userId, long categoryId, String title) throws Exception {
		CreateEventRequest request = new CreateEventRequest();
		request.setAnnotation(ANNOTATION);
		request.setCategory(categoryId);
		request.setDescription(DESCRIPTION);
		request.setEventDate(LocalDateTime.now().plusDays(2));
		request.setLocation(new LocationDto(36.75F, -115.25F));
		request.setTitle(title);
		String body = mockMvc.perform(post("/users/{userId}/events", userId)
						.contentType(MediaType.APPLICATION_JSON)
						.content(json(request)))
				.andExpect(status().isCreated())
				.andReturn()
				.getResponse()
				.getContentAsString();
		return objectMapper.readTree(body).get("id").asLong();
	}

	private String json(Object value) throws Exception {
		return objectMapper.writeValueAsString(value);
	}
}
