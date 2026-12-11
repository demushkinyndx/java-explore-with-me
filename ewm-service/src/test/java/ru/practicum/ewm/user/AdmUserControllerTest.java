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

import static org.hamcrest.Matchers.is;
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
    @DisplayName("имя длиннее 64 символов возвращает 400")
    void create_whenLocalPartTooLong_returnsBadRequest() throws Exception {
        mockMvc.perform(post("/admin/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(user("Маркус Зоргенфрей", "m".repeat(65) + "@transhumanism.inc"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is("BAD_REQUEST")));
    }

    @Test
    @DisplayName("имя из 64 символов создаёт пользователя")
    void create_whenLocalPartAtLimit_returnsCreated() throws Exception {
        mockMvc.perform(post("/admin/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(user("Маркус Зоргенфрей", "m".repeat(64) + "@transhumanism.inc"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email", is("m".repeat(64) + "@transhumanism.inc")));
    }

    @Test
    @DisplayName("метка домена длиннее 63 символов возвращает 400")
    void create_whenDomainLabelTooLong_returnsBadRequest() throws Exception {
        mockMvc.perform(post("/admin/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(user("Маркус Зоргенфрей", "markus.zorgenfrey@" + "b".repeat(64) + ".inc"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is("BAD_REQUEST")));
    }

    @Test
    @DisplayName("метка домена из 63 символов создаёт пользователя")
    void create_whenDomainLabelAtLimit_returnsCreated() throws Exception {
        String email = "a@" + "b".repeat(63) + ".ru";
        mockMvc.perform(post("/admin/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(user("Маркус Зоргенфрей", email))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email", is(email)));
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
        return new CreateUserRequest(email, name);
    }

    private String json(Object value) throws Exception {
        return objectMapper.writeValueAsString(value);
    }
}
