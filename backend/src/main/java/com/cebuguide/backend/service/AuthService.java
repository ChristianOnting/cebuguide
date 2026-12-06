package com.cebuguide.backend.service;

import com.cebuguide.backend.dto.AuthResponse;
import com.cebuguide.backend.dto.LoginRequest;
import com.cebuguide.backend.dto.RegisterRequest;
import com.cebuguide.backend.dto.UserResponse;
import com.cebuguide.backend.exception.DuplicateEmailException;
import com.cebuguide.backend.exception.InvalidCredentialsException;
import com.cebuguide.backend.exception.TooManyAttemptsException;
import com.cebuguide.backend.model.RevokedToken;
import com.cebuguide.backend.model.Role;
import com.cebuguide.backend.model.User;
import com.cebuguide.backend.repository.RevokedTokenRepository;
import com.cebuguide.backend.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;

@Service
public class AuthService {

    private final UserRepository users;
    private final RevokedTokenRepository revokedTokens;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final int maxLoginAttempts;
    private final Duration lockDuration;

    public AuthService(UserRepository users, RevokedTokenRepository revokedTokens,
                       PasswordEncoder passwordEncoder, JwtService jwtService,
                       @Value("${app.security.max-login-attempts:5}") int maxLoginAttempts,
                       @Value("${app.security.lock-minutes:15}") long lockMinutes) {
        this.users = users;
        this.revokedTokens = revokedTokens;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.maxLoginAttempts = maxLoginAttempts;
        this.lockDuration = Duration.ofMinutes(lockMinutes);
    }

    /** Public registration always creates a TOURIST account (FR-025). */
    @Transactional
    public User register(RegisterRequest request) {
        String email = request.email().trim().toLowerCase();
        if (users.existsByEmailIgnoreCase(email)) {
            throw new DuplicateEmailException();
        }
        User user = new User(request.name().trim(), email, passwordEncoder.encode(request.password()), Role.TOURIST);
        try {
            return users.save(user);
        } catch (DataIntegrityViolationException e) {
            throw new DuplicateEmailException();
        }
    }

    /**
     * The failed-attempt counter must still be saved when the login is refused, so a wrong password
     * does not roll the transaction back (noRollbackFor).
     */
    @Transactional(noRollbackFor = InvalidCredentialsException.class)
    public AuthResponse login(LoginRequest request) {
        User user = users.findByEmailIgnoreCase(request.email().trim())
                .orElseThrow(InvalidCredentialsException::new);
        Instant now = Instant.now();
        if (user.isLocked(now)) {
            long minutesLeft = Math.max(1, Duration.between(now, user.getLockedUntil()).toMinutes() + 1);
            throw new TooManyAttemptsException(minutesLeft);
        }
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            user.registerFailedLogin(maxLoginAttempts, lockDuration);
            users.save(user);
            throw new InvalidCredentialsException();
        }
        user.clearLoginFailures();
        users.save(user);
        JwtService.Token token = jwtService.generate(user);
        return new AuthResponse(token.value(), token.expiresAt(), UserResponse.from(user));
    }

    /** Terminates the session: the token is stored as revoked and rejected from now on. */
    @Transactional
    public void logout(Jwt jwt) {
        revokedTokens.deleteByExpiresAtBefore(Instant.now());
        if (!revokedTokens.existsById(jwt.getId())) {
            revokedTokens.save(new RevokedToken(jwt.getId(), jwt.getExpiresAt()));
        }
    }

    @Transactional(readOnly = true)
    public User currentUser(Jwt jwt) {
        return users.findById(Long.valueOf(jwt.getSubject()))
                .orElseThrow(InvalidCredentialsException::new);
    }
}
