package com.streampick.auth;

import com.streampick.user.Role;
import com.streampick.user.User;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class AuthDtos {

	private AuthDtos() {
	}

	public record RegisterRequest(@NotBlank @Email @Size(max = 254) String email,
			@NotBlank @Size(min = 8, max = 72) String password, @NotBlank @Size(max = 50) String displayName) {
	}

	public record LoginRequest(@NotBlank @Email String email, @NotBlank String password) {
	}

	public record UserResponse(Long id, String email, String displayName, Role role) {
		public static UserResponse from(User user) {
			return new UserResponse(user.getId(), user.getEmail(), user.getDisplayName(), user.getRole());
		}
	}

	public record AuthResponse(String token, String tokenType, long expiresInSeconds, UserResponse user) {
	}
}
