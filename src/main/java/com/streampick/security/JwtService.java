package com.streampick.security;

import java.time.Duration;
import java.time.Instant;
import java.util.Date;

import javax.crypto.SecretKey;

import org.springframework.stereotype.Service;

import com.streampick.user.Role;
import com.streampick.user.User;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;

/** Issues and verifies HS256-signed access tokens. */
@Service
public class JwtService {

	private static final String ISSUER = "streampick";

	private final SecretKey key;

	private final Duration ttl;

	public JwtService(JwtProperties properties) {
		this.key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(properties.secret()));
		this.ttl = properties.ttl();
	}

	public String issue(User user) {
		return issue(user.getId(), user.getEmail(), user.getRole());
	}

	public String issue(Long userId, String email, Role role) {
		Instant now = Instant.now();
		return Jwts.builder()
			.issuer(ISSUER)
			.subject(String.valueOf(userId))
			.claim("email", email)
			.claim("role", role.name())
			.issuedAt(Date.from(now))
			.expiration(Date.from(now.plus(ttl)))
			.signWith(key)
			.compact();
	}

	/**
	 * Verifies the signature, issuer and expiry, then returns the caller.
	 * @throws JwtException if the token is invalid, tampered with or expired
	 */
	public AuthUser parse(String token) {
		Claims claims = Jwts.parser()
			.verifyWith(key)
			.requireIssuer(ISSUER)
			.build()
			.parseSignedClaims(token)
			.getPayload();
		try {
			return new AuthUser(Long.valueOf(claims.getSubject()), claims.get("email", String.class),
					Role.valueOf(claims.get("role", String.class)));
		}
		catch (RuntimeException ex) {
			throw new JwtException("Malformed token claims", ex);
		}
	}

	public long ttlSeconds() {
		return ttl.toSeconds();
	}
}
