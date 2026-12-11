package ru.practicum.ewm.category;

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
import ru.practicum.ewm.category.repository.CategoryRepository;

import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("Категории")
class CategoryControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Autowired
	private CategoryRepository categoryRepository;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@BeforeEach
	void clean() {
		jdbcTemplate.execute("DELETE FROM compilation_events");
		jdbcTemplate.execute("DELETE FROM compilations");
		jdbcTemplate.execute("DELETE FROM requests");
		jdbcTemplate.execute("DELETE FROM events");
		categoryRepository.deleteAll();
	}

	@Test
	@DisplayName("категорию со связанным событием удалить нельзя")
	void delete_whenCategoryHasEvents_returnsConflict() throws Exception {
		long catId = createCategory("Мистерии");
		jdbcTemplate.update("DELETE FROM users WHERE email = 'markus.zorgenfrey@transhumanism.inc'");
		jdbcTemplate.update(
				"INSERT INTO users (name, email) VALUES ('Маркус Зоргенфрей', 'markus.zorgenfrey@transhumanism.inc')");
		Long userId = jdbcTemplate.queryForObject(
				"SELECT id FROM users WHERE email = 'markus.zorgenfrey@transhumanism.inc'", Long.class);
		jdbcTemplate.update("""
				INSERT INTO events (
					annotation, description, title, event_date, created_on, paid,
					participant_limit, request_moderation, state, category_id, initiator_id, lat, lon
				) VALUES (
					'Вынос Мозга на колесе обозрения',
					'Мозг Прекрасного везут в чемодане к фабрике жизнеобеспечения в Неваде',
					'Вынос Мозга', TIMESTAMP '2030-01-01 10:00:00', TIMESTAMP '2030-01-01 09:00:00',
					FALSE, 0, TRUE, 'PENDING', ?, ?, 36.75, -115.25
				)
				""", catId, userId);

		this.mockMvc.perform(delete("/admin/categories/{catId}", catId))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.status", is("CONFLICT")))
				.andExpect(jsonPath("$.message", is("Существуют события, связанные с категорией")));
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

	private String json(Object value) throws Exception {
		return objectMapper.writeValueAsString(value);
	}
}
