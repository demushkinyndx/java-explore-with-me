package ru.practicum.ewm.user;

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
import ru.practicum.ewm.user.dto.CreateUserRequest;
import ru.practicum.ewm.user.repository.UserRepository;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("AdminUserController")
class AdmUserControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@BeforeEach
	void clean() {
		jdbcTemplate.execute("DELETE FROM compilation_events");
		jdbcTemplate.execute("DELETE FROM compilations");
		jdbcTemplate.execute("DELETE FROM requests");
		jdbcTemplate.execute("DELETE FROM events");
		userRepository.deleteAll();
	}

	@Test
	@DisplayName("POST /admin/users создаёт пользователя")
	void create_shouldReturnCreatedUser() throws Exception {
		mockMvc.perform(post("/admin/users")
						.contentType(MediaType.APPLICATION_JSON)
						.content(json(user("Маркус Зоргенфрей", "markus.zorgenfrey@transhumanism.inc"))))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").isNumber())
				.andExpect(jsonPath("$.name", is("Маркус Зоргенфрей")))
				.andExpect(jsonPath("$.email", is("markus.zorgenfrey@transhumanism.inc")));
	}

	@Test
	@DisplayName("повторный email возвращает 409")
	void create_whenEmailExists_returnsConflict() throws Exception {
		createUser("Маркус Зоргенфрей", "markus.zorgenfrey@transhumanism.inc");

		mockMvc.perform(post("/admin/users")
						.contentType(MediaType.APPLICATION_JSON)
						.content(json(user("Атон Гольденштерн", "markus.zorgenfrey@transhumanism.inc"))))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.status", is("CONFLICT")));
	}

	@Test
	@DisplayName("короткое имя возвращает 400")
	void create_whenNameTooShort_returnsBadRequest() throws Exception {
		mockMvc.perform(post("/admin/users")
						.contentType(MediaType.APPLICATION_JSON)
						.content(json(user("М", "manya@openbrain.inc"))))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status", is("BAD_REQUEST")));
	}

	@Test
	@DisplayName("GET фильтрует по ids и применяет from/size как смещение")
	void getUsers_shouldFilterByIdsAndOffset() throws Exception {
		long first = createUser("Маркус Зоргенфрей", "markus.zorgenfrey@transhumanism.inc");
		long second = createUser("Маня", "manya@openbrain.inc");
		long third = createUser("Ломас", "lomas@transhumanism.inc");

		mockMvc.perform(get("/admin/users")
						.param("ids", String.valueOf(first), String.valueOf(second), String.valueOf(third))
						.param("from", "1")
						.param("size", "1"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(1)))
				.andExpect(jsonPath("$[0].id", is((int) second)));
	}

	@Test
	@DisplayName("отрицательный from возвращает 400")
	void getUsers_whenFromNegative_returnsBadRequest() throws Exception {
		mockMvc.perform(get("/admin/users").param("from", "-1"))
				.andExpect(status().isBadRequest());
	}

	@Test
	@DisplayName("DELETE удаляет пользователя, повторный DELETE возвращает 404")
	void delete_shouldRemoveUser() throws Exception {
		long userId = createUser("Маркус Зоргенфрей", "markus.zorgenfrey@transhumanism.inc");

		mockMvc.perform(delete("/admin/users/{userId}", userId))
				.andExpect(status().isNoContent());
		mockMvc.perform(delete("/admin/users/{userId}", userId))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.status", is("NOT_FOUND")));
	}

	private long createUser(String name, String email) throws Exception {
		String body = mockMvc.perform(post("/admin/users")
						.contentType(MediaType.APPLICATION_JSON)
						.content(json(user(name, email))))
				.andExpect(status().isCreated())
				.andReturn()
				.getResponse()
				.getContentAsString();
		return objectMapper.readTree(body).get("id").asLong();
	}

	private CreateUserRequest user(String name, String email) {
		return CreateUserRequest.builder()
				.name(name)
				.email(email)
				.build();
	}

	private String json(Object value) throws Exception {
		return objectMapper.writeValueAsString(value);
	}
}
