package com.slotrelay.service;

import com.slotrelay.dto.LoginRequest;
import com.slotrelay.dto.RegisterRequest;
import com.slotrelay.dto.TokenResponse;
import com.slotrelay.entity.Role;
import com.slotrelay.entity.User;
import com.slotrelay.exception.ConflictException;
import com.slotrelay.repository.UserRepository;
import com.slotrelay.security.TokenService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;

    public AuthService(UserRepository users, PasswordEncoder passwordEncoder, TokenService tokenService) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
    }

    /** Everyone who registers is a normal USER. The only ADMIN is created at startup by DataSeeder. */
    public TokenResponse register(RegisterRequest request) {
        User user = new User(request.name(), request.email(),
                passwordEncoder.encode(request.password()), Role.USER);
        try {
            users.save(user);
        } catch (DataIntegrityViolationException e) {
            // The UNIQUE rule on users.email decides, so two simultaneous sign-ups cannot both succeed.
            throw new ConflictException("Email is already registered");
        }
        return new TokenResponse(tokenService.createToken(user));
    }

    public TokenResponse login(LoginRequest request) {
        // One message for both cases, so nobody can find out which emails are registered.
        User user = users.findByEmail(request.email())
                .filter(u -> passwordEncoder.matches(request.password(), u.getPasswordHash()))
                .orElseThrow(() -> new BadCredentialsException("Wrong email or password"));
        return new TokenResponse(tokenService.createToken(user));
    }
}
