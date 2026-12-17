package com.streampick.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.streampick.auth.AuthDtos.AuthResponse;
import com.streampick.auth.AuthDtos.LoginRequest;
import com.streampick.auth.AuthDtos.RegisterRequest;
import com.streampick.common.ConflictException;
import com.streampick.common.InvalidCredentialsException;
import com.streampick.security.JwtService;
import com.streampick.user.Role;
import com.streampick.user.User;
import com.streampick.user.UserRepository;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

	@Mock
	private UserRepository users;

	@Mock
	private JwtService jwtService;

	private final PasswordEncoder encoder = new BCryptPasswordEncoder(4);

	private AuthService service() {
		return new AuthService(users, encoder, jwtService);
	}

	@Test
	void registersANormalUserWithAHashedPasswordAndNormalizedEmail() {
		when(users.existsByEmail("asha@example.com")).thenReturn(false);
		when(users.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
		when(jwtService.issue(any(User.class))).thenReturn("token");

		AuthResponse response = service().register(new RegisterRequest("  Asha@Example.com ", "password123", "Asha"));

		ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
		verify(users).save(saved.capture());
		assertThat(saved.getValue().getEmail()).isEqualTo("asha@example.com");
		assertThat(saved.getValue().getRole()).isEqualTo(Role.USER);
		assertThat(saved.getValue().getPasswordHash()).isNotEqualTo("password123");
		assertThat(encoder.matches("password123", saved.getValue().getPasswordHash())).isTrue();
		assertThat(response.token()).isEqualTo("token");
		assertThat(response.tokenType()).isEqualTo("Bearer");
	}

	@Test
	void rejectsADuplicateEmail() {
		when(users.existsByEmail("asha@example.com")).thenReturn(true);

		assertThatThrownBy(() -> service().register(new RegisterRequest("asha@example.com", "password123", "Asha")))
			.isInstanceOf(ConflictException.class);
		verify(users, never()).save(any());
	}

	@Test
	void rejectsAWrongPassword() {
		User user = new User("asha@example.com", "Asha", encoder.encode("password123"), Role.USER);
		when(users.findByEmail("asha@example.com")).thenReturn(Optional.of(user));

		assertThatThrownBy(() -> service().login(new LoginRequest("asha@example.com", "wrong-password")))
			.isInstanceOf(InvalidCredentialsException.class);
	}

	@Test
	void rejectsAnUnknownEmailWithTheSameError() {
		when(users.findByEmail("nobody@example.com")).thenReturn(Optional.empty());

		assertThatThrownBy(() -> service().login(new LoginRequest("nobody@example.com", "password123")))
			.isInstanceOf(InvalidCredentialsException.class)
			.hasMessage("Invalid email or password");
	}
}
