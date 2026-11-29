package com.example.bookstore.service;

import com.example.bookstore.dto.Dtos.LoginRequest;
import com.example.bookstore.dto.Dtos.RegisterRequest;
import com.example.bookstore.dto.Dtos.RegisterResponse;
import com.example.bookstore.dto.Dtos.TokenResponse;
import com.example.bookstore.exception.ApiException;
import com.example.bookstore.model.User;
import com.example.bookstore.repository.UserRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

@Service
public class AuthService {
    private static final Duration TOKEN_TTL = Duration.ofHours(1);

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final JwtEncoder jwtEncoder;
    private final String adminEmail;

    public AuthService(
            UserRepository users,
            PasswordEncoder encoder,
            JwtEncoder jwtEncoder,
            @Value("${app.admin-email:}") String adminEmail) {
        this.users = users;
        this.encoder = encoder;
        this.jwtEncoder = jwtEncoder;
        this.adminEmail = adminEmail.toLowerCase(Locale.ROOT);
    }

    public RegisterResponse register(RegisterRequest req) {
        String email = req.email().toLowerCase(Locale.ROOT);
        if (users.existsByEmail(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "Email already registered");
        }
        String role = !adminEmail.isEmpty() && adminEmail.equals(email) ? "ADMIN" : "CUSTOMER";
        User saved = users.save(new User(email, encoder.encode(req.password()), role));
        return new RegisterResponse(saved.getId(), saved.getEmail(), saved.getRole());
    }

    public TokenResponse login(LoginRequest req) {
        User user = users.findByEmail(req.email().toLowerCase(Locale.ROOT))
                .filter(u -> encoder.matches(req.password(), u.getPasswordHash()))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid credentials"));

        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(String.valueOf(user.getId()))
                .issuedAt(now)
                .expiresAt(now.plus(TOKEN_TTL))
                .claim("role", user.getRole())
                .build();
        String token = jwtEncoder
                .encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();
        return new TokenResponse(token);
    }
}
