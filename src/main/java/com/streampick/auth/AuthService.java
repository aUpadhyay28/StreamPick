package com.streampick.auth;

import java.util.Locale;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.streampick.auth.AuthDtos.AuthResponse;
import com.streampick.auth.AuthDtos.LoginRequest;
import com.streampick.auth.AuthDtos.RegisterRequest;
import com.streampick.auth.AuthDtos.UserResponse;
import com.streampick.common.ConflictException;
import com.streampick.common.InvalidCredentialsException;
import com.streampick.common.NotFoundException;
import com.streampick.security.JwtService;
import com.streampick.user.Role;
import com.streampick.user.User;
import com.streampick.user.UserRepository;

@Service
public class AuthService {

	private final UserRepository users;

	private final PasswordEncoder passwordEncoder;

	private final JwtService jwtService;

	public AuthService(UserRepository users, PasswordEncoder passwordEncoder, JwtService jwtService) {
		this.users = users;
		this.passwordEncoder = passwordEncoder;
		this.jwtService = jwtService;
	}

	@Transactional
	public AuthResponse register(RegisterRequest request) {
		String email = normalize(request.email());
		if (users.existsByEmail(email)) {
			throw new ConflictException("An account with this email already exists");
		}
		User user = users.save(new User(email, request.displayName().trim(),
				passwordEncoder.encode(request.password()), Role.USER));
		return tokenFor(user);
	}

	@Transactional(readOnly = true)
	public AuthResponse login(LoginRequest request) {
		User user = users.findByEmail(normalize(request.email()))
			.filter(u -> passwordEncoder.matches(request.password(), u.getPasswordHash()))
			.orElseThrow(InvalidCredentialsException::new);
		return tokenFor(user);
	}

	@Transactional(readOnly = true)
	public UserResponse me(Long userId) {
		return users.findById(userId).map(UserResponse::from).orElseThrow(() -> new NotFoundException("User not found"));
	}

	private AuthResponse tokenFor(User user) {
		return new AuthResponse(jwtService.issue(user), "Bearer", jwtService.ttlSeconds(), UserResponse.from(user));
	}

	private static String normalize(String email) {
		return email.trim().toLowerCase(Locale.ROOT);
	}
}
