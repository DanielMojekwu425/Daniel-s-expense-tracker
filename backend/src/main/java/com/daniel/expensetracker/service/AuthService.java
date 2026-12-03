package com.daniel.expensetracker.service;

import com.daniel.expensetracker.common.ApiException;
import com.daniel.expensetracker.config.JwtService;
import com.daniel.expensetracker.dto.AuthDtos.*;
import com.daniel.expensetracker.entity.User;
import com.daniel.expensetracker.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.ZoneId;
import java.util.Locale;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final UserDefaultsSeeder defaultsSeeder;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            UserDefaultsSeeder defaultsSeeder
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.defaultsSeeder = defaultsSeeder;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "An account with this email already exists");
        }

        String currency = normalizeCurrency(request.baseCurrency(), "NGN");
        String timezone = validateTimezone(request.timezone(), "Africa/Lagos");

        User user = new User();
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setFullName(request.fullName() == null ? null : request.fullName().trim());
        user.setBaseCurrency(currency);
        user.setTimezone(timezone);

        User saved = userRepository.save(user);
        defaultsSeeder.seedForNewUser(saved.getId(), saved.getBaseCurrency());

        String token = jwtService.generateToken(saved.getId(), saved.getEmail());
        return new AuthResponse(token, toProfile(saved));
    }

    public AuthResponse login(LoginRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password"));

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password");
        }

        String token = jwtService.generateToken(user.getId(), user.getEmail());
        return new AuthResponse(token, toProfile(user));
    }

    public UserProfileResponse getProfile(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));
        return toProfile(user);
    }

    @Transactional
    public UserProfileResponse updateProfile(Long userId, UpdateProfileRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));

        if (request.fullName() != null) {
            user.setFullName(request.fullName().trim());
        }
        if (request.baseCurrency() != null && !request.baseCurrency().isBlank()) {
            user.setBaseCurrency(normalizeCurrency(request.baseCurrency(), user.getBaseCurrency()));
        }
        if (request.timezone() != null && !request.timezone().isBlank()) {
            user.setTimezone(validateTimezone(request.timezone(), user.getTimezone()));
        }

        return toProfile(userRepository.save(user));
    }

    private String normalizeCurrency(String raw, String fallback) {
        if (raw == null || raw.isBlank()) return fallback;
        return raw.trim().toUpperCase(Locale.ROOT);
    }

    private String validateTimezone(String raw, String fallback) {
        if (raw == null || raw.isBlank()) return fallback;
        try {
            return ZoneId.of(raw.trim()).getId();
        } catch (Exception ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid timezone: " + raw);
        }
    }

    private UserProfileResponse toProfile(User user) {
        return new UserProfileResponse(
                user.getId(),
                user.getEmail(),
                user.getFullName(),
                user.getBaseCurrency(),
                user.getTimezone(),
                user.getCreatedAt()
        );
    }
}
