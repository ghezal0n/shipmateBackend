package com.example.cost;

import com.example.cost.controller.AuthController;
import com.example.cost.controller.CalculFormController;
import com.example.cost.entity.CalculForm;
import com.example.cost.entity.User;
import com.example.cost.repository.CalculFormRepository;
import com.example.cost.repository.UserRepository;
import com.example.cost.security.JwtAuthenticationFilter;
import com.example.cost.security.JwtService;
import com.example.cost.security.SecurityConfig;
import com.example.cost.service.AuthService;
import com.example.cost.service.CalculFormService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest({AuthController.class, CalculFormController.class})
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, JwtService.class,
        AuthService.class, CalculFormService.class})
@TestPropertySource(properties = "jwt.secret=test-secret-test-secret-test-secret-1234")
class AuthSecurityTest {

    @Autowired MockMvc mvc;
    @Autowired JwtService jwtService;
    @Autowired PasswordEncoder passwordEncoder;
    @MockitoBean UserRepository userRepository;
    @MockitoBean CalculFormRepository formRepository;

    private User user;
    private String token;

    @BeforeEach
    void setUp() {
        user = new User("user@test.com", passwordEncoder.encode("old-pass"), "user");
        token = jwtService.generateToken("user@test.com", "USER");
        when(userRepository.findByEmail("user@test.com")).thenReturn(Optional.of(user));
        when(userRepository.save(any())).thenAnswer(i -> i.getArgument(0));
        when(formRepository.save(any())).thenAnswer(i -> i.getArgument(0));
    }

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) {
        return request.contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private MockHttpServletRequestBuilder asUser(MockHttpServletRequestBuilder request) {
        return request.header("Authorization", "Bearer " + token);
    }

    @Test void registerIgnoresRoleAndIdAndHidesPassword() throws Exception {
        mvc.perform(json(post("/api/auth/register"),
                        "{\"id\":1,\"role\":\"ADMIN\",\"email\":\"new@test.com\",\"username\":\"new\",\"password\":\"pw\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("USER"))
                .andExpect(jsonPath("$.username").value("new"))
                .andExpect(jsonPath("$.password").doesNotExist());

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(saved.capture());
        assertNull(saved.getValue().getId());
        assertEquals("USER", saved.getValue().getRole());
        assertTrue(passwordEncoder.matches("pw", saved.getValue().getPassword()));
    }

    @Test void registerRejectsTakenEmailAndMissingPassword() throws Exception {
        mvc.perform(json(post("/api/auth/register"), "{\"email\":\"user@test.com\",\"password\":\"pw\"}"))
                .andExpect(status().isConflict());
        mvc.perform(json(post("/api/auth/register"), "{\"email\":\"new@test.com\"}"))
                .andExpect(status().isBadRequest());
        verify(userRepository, never()).save(any());
    }

    @Test void loginIsStillPublic() throws Exception {
        mvc.perform(json(post("/api/auth/login"), "{\"email\":\"user@test.com\",\"password\":\"old-pass\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty());
        mvc.perform(json(post("/api/auth/login"), "{\"email\":\"user@test.com\",\"password\":\"bad\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test void accountUpdatesNeedAToken() throws Exception {
        mvc.perform(json(put("/api/auth/updateInfo"), "{}")).andExpect(status().isUnauthorized());
        mvc.perform(json(put("/api/auth/updatePassword"), "{}")).andExpect(status().isUnauthorized());
    }

    @Test void accountUpdatesHidePassword() throws Exception {
        mvc.perform(asUser(json(put("/api/auth/updatePassword"),
                        "{\"oldPassword\":\"bad\",\"newPassword\":\"new-pass\"}")))
                .andExpect(status().isBadRequest());
        mvc.perform(asUser(json(put("/api/auth/updatePassword"),
                        "{\"oldPassword\":\"old-pass\",\"newPassword\":\"new-pass\"}")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.password").doesNotExist());
        mvc.perform(asUser(json(put("/api/auth/updateInfo"),
                        "{\"email\":\"user@test.com\",\"username\":\"renamed\"}")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("renamed"))
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test void formsBelongToTheLoggedInUser() throws Exception {
        CalculForm form = new CalculForm();
        form.setUser(user);
        when(formRepository.findByUser(user)).thenReturn(List.of(form));

        mvc.perform(get("/api/forms")).andExpect(status().isUnauthorized());
        mvc.perform(asUser(get("/api/forms")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].user").doesNotExist());

        mvc.perform(asUser(json(post("/api/forms"), "{\"id\":7,\"champ1\":2,\"champ2\":3}")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(5.0));
        ArgumentCaptor<CalculForm> saved = ArgumentCaptor.forClass(CalculForm.class);
        verify(formRepository).save(saved.capture());
        assertNull(saved.getValue().getId());
        assertSame(user, saved.getValue().getUser());
    }
}
