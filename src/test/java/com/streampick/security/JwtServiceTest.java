package com.streampick.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.util.Base64;

import org.junit.jupiter.api.Test;

import com.streampick.user.Role;

import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;

class JwtServiceTest {

	private static String key(char fill) {
		return Base64.getEncoder().encodeToString(String.valueOf(fill).repeat(48).getBytes());
	}

	private final JwtService jwt = new JwtService(new JwtProperties(key('a'), Duration.ofHours(1)));

	@Test
	void roundTripsTheCaller() {
		AuthUser user = jwt.parse(jwt.issue(12L, "asha@example.com", Role.ADMIN));

		assertThat(user).isEqualTo(new AuthUser(12L, "asha@example.com", Role.ADMIN));
	}

	@Test
	void rejectsATamperedToken() {
		String token = jwt.issue(12L, "asha@example.com", Role.USER);
		String[] parts = token.split("\\.");
		String forgedPayload = Base64.getUrlEncoder()
			.withoutPadding()
			.encodeToString(new String(Base64.getUrlDecoder().decode(parts[1])).replace("USER", "ADMIN").getBytes());

		assertThatThrownBy(() -> jwt.parse(parts[0] + "." + forgedPayload + "." + parts[2]))
			.isInstanceOf(JwtException.class);
	}

	@Test
	void rejectsATokenSignedWithAnotherKey() {
		JwtService other = new JwtService(new JwtProperties(key('b'), Duration.ofHours(1)));

		assertThatThrownBy(() -> jwt.parse(other.issue(12L, "asha@example.com", Role.USER)))
			.isInstanceOf(JwtException.class);
	}

	@Test
	void rejectsAnExpiredToken() {
		JwtService expired = new JwtService(new JwtProperties(key('a'), Duration.ofMinutes(-5)));

		assertThatThrownBy(() -> jwt.parse(expired.issue(12L, "asha@example.com", Role.USER)))
			.isInstanceOf(ExpiredJwtException.class);
	}

	@Test
	void rejectsGarbage() {
		assertThatThrownBy(() -> jwt.parse("not-a-jwt")).isInstanceOf(JwtException.class);
	}
}
