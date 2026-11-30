package com.example.cost;

import com.example.cost.controller.HealthController;
import com.example.cost.repository.UserRepository;
import com.example.cost.security.JwtAuthenticationFilter;
import com.example.cost.security.JwtService;
import com.example.cost.security.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.head;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(HealthController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, JwtService.class})
@TestPropertySource(properties = "jwt.secret=test-secret-test-secret-test-secret-1234")
class HealthControllerTest {

    @Autowired MockMvc mvc;
    @MockitoBean UserRepository userRepository;

    @Test
    void healthIsPublic() throws Exception {
        mvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ok"));
    }

    @Test
    void headIsPublic() throws Exception {
        // UptimeRobot checks with HEAD by default
        mvc.perform(head("/api/health")).andExpect(status().isOk());
    }

    @Test
    void otherMethodsStayProtected() throws Exception {
        mvc.perform(post("/api/health")).andExpect(status().isUnauthorized());
    }
}
