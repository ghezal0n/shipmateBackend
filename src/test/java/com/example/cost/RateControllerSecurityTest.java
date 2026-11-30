package com.example.cost;

import com.example.cost.controller.RateController;
import com.example.cost.entity.User;
import com.example.cost.repository.UserRepository;
import com.example.cost.security.JwtAuthenticationFilter;
import com.example.cost.security.JwtService;
import com.example.cost.security.SecurityConfig;
import com.example.cost.service.RateService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(RateController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, JwtService.class})
@TestPropertySource(properties = "jwt.secret=test-secret-test-secret-test-secret-1234")
class RateControllerSecurityTest {

    @Autowired MockMvc mvc;
    @Autowired JwtService jwtService;
    @MockitoBean UserRepository userRepository;
    @MockitoBean RateService rateService;

    private String userToken;
    private String adminToken;

    @BeforeEach
    void setUp() {
        User user = new User("user@test.com", "x", "user");
        User admin = new User("admin@test.com", "x", "admin");
        admin.setRole("ADMIN");
        when(userRepository.findByEmail("user@test.com")).thenReturn(Optional.of(user));
        when(userRepository.findByEmail("admin@test.com")).thenReturn(Optional.of(admin));
        when(rateService.getOverrides()).thenReturn(Map.of());
        when(rateService.replaceOverrides(any())).thenReturn(Map.of());
        userToken = jwtService.generateToken("user@test.com", "USER");
        // Even a forged "ADMIN" claim must not help: the role comes from the DB.
        adminToken = jwtService.generateToken("admin@test.com", "ADMIN");
    }

    private static final String BODY = "{\"antwerp\":{\"thcOrigin\":210.0}}";

    @Test void anyoneCanReadWithoutAccount() throws Exception {
        mvc.perform(get("/api/rates")).andExpect(status().isOk());
    }

    @Test void anonymousCannotWriteOrReset() throws Exception {
        mvc.perform(put("/api/rates").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(delete("/api/rates")).andExpect(status().isUnauthorized());
    }

    @Test void invalidTokenCanStillRead() throws Exception {
        mvc.perform(get("/api/rates").header("Authorization", "Bearer not-a-valid-token"))
                .andExpect(status().isOk());
    }

    @Test void userCanRead() throws Exception {
        mvc.perform(get("/api/rates").header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk());
    }

    @Test void userCannotWriteOrReset() throws Exception {
        mvc.perform(put("/api/rates").header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/rates").header("Authorization", "Bearer " + userToken))
                .andExpect(status().isForbidden());
    }

    @Test void userWithForgedAdminClaimCannotWrite() throws Exception {
        String forged = jwtService.generateToken("user@test.com", "ADMIN");
        mvc.perform(put("/api/rates").header("Authorization", "Bearer " + forged)
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isForbidden());
    }

    @Test void adminCanWriteAndReset() throws Exception {
        mvc.perform(put("/api/rates").header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isOk());
        mvc.perform(delete("/api/rates").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNoContent());
    }
}
