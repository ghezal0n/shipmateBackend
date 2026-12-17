package com.example.cost.service;

import com.example.cost.dto.*;
import com.example.cost.entity.User;
import com.example.cost.repository.UserRepository;
import com.example.cost.security.JwtService;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;
    private final PasswordEncoder passwordEncoder;

    public AuthService(UserRepository userRepository, JwtService jwtService,
                       AuthenticationManager authenticationManager,
                       PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.jwtService = jwtService;
        this.authenticationManager = authenticationManager;
        this.passwordEncoder = passwordEncoder;
    }

    public AuthResponse login(AuthRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword())
        );

        // ── NEW: include role in generated token ──────────────────
        User user = userRepository.findByEmail(request.getEmail()).orElseThrow();
        String token = jwtService.generateToken(request.getEmail(), user.getRole());
        // ─────────────────────────────────────────────────────────

        return new AuthResponse(token, user.getRole());
    }

    public UserResponse register(RegisterRequest req) {
        requireText(req.getEmail(), "Email obligatoire");
        requireText(req.getPassword(), "Mot de passe obligatoire");
        requireEmailAvailable(req.getEmail());
        // Always a new "USER" account: id and role never come from the client
        User user = new User(req.getEmail(), passwordEncoder.encode(req.getPassword()), req.getUsername());
        return UserResponse.from(userRepository.save(user));
    }

    public UserResponse updatePassword(String email, UpdatePasswordRequest req) {
        User user = userRepository.findByEmail(email).orElseThrow();
        requireText(req.getOldPassword(), "Ancien mot de passe obligatoire");
        requireText(req.getNewPassword(), "Nouveau mot de passe obligatoire");
        if (!passwordEncoder.matches(req.getOldPassword(), user.getPassword())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ancien mot de passe incorrect");
        }
        user.setPassword(passwordEncoder.encode(req.getNewPassword()));
        return UserResponse.from(userRepository.save(user));
    }

    public UserResponse updateInfo(String email, UpdateUserRequest req) {
        User user = userRepository.findByEmail(email).orElseThrow();
        requireText(req.getEmail(), "Email obligatoire");
        if (!req.getEmail().equals(user.getEmail())) {
            requireEmailAvailable(req.getEmail());
        }
        user.setEmail(req.getEmail());
        user.setUsername(req.getUsername());
        return UserResponse.from(userRepository.save(user));
    }

    private void requireEmailAvailable(String email) {
        if (userRepository.findByEmail(email).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email déjà utilisé");
        }
    }

    private static void requireText(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
        }
    }
}