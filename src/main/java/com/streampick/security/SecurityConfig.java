package com.streampick.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import com.streampick.user.UserRepository;

import jakarta.servlet.http.HttpServletResponse;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

	private static final String[] PUBLIC = { "/api/auth/register", "/api/auth/login", "/v3/api-docs/**",
			"/swagger-ui/**", "/swagger-ui.html", "/error" };

	@Bean
	SecurityFilterChain securityFilterChain(HttpSecurity http, JwtService jwtService) throws Exception {
		http.csrf(csrf -> csrf.disable()) // stateless API: no cookies, so no CSRF exposure
			.sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
			.authorizeHttpRequests(auth -> auth.requestMatchers(PUBLIC)
				.permitAll()
				.requestMatchers(HttpMethod.GET, "/api/content", "/api/content/*")
				.permitAll()
				.anyRequest()
				.authenticated())
			.exceptionHandling(ex -> ex
				.authenticationEntryPoint((req, res, e) -> writeProblem(res, 401, "Unauthorized",
						"Missing, invalid or expired token"))
				.accessDeniedHandler((req, res, e) -> writeProblem(res, 403, "Forbidden",
						"You do not have permission to do this")))
			.addFilterBefore(new JwtAuthFilter(jwtService), UsernamePasswordAuthenticationFilter.class);
		return http.build();
	}

	@Bean
	PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder();
	}

	/** Backs Spring Security's user lookup with the users table (also stops the default in-memory user). */
	@Bean
	UserDetailsService userDetailsService(UserRepository users) {
		return email -> users.findByEmail(email)
			.map(u -> org.springframework.security.core.userdetails.User.withUsername(u.getEmail())
				.password(u.getPasswordHash())
				.roles(u.getRole().name())
				.build())
			.orElseThrow(() -> new UsernameNotFoundException(email));
	}

	private static void writeProblem(HttpServletResponse res, int status, String title, String detail)
			throws java.io.IOException {
		res.setStatus(status);
		res.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
		res.getWriter()
			.write("{\"title\":\"" + title + "\",\"status\":" + status + ",\"detail\":\"" + detail + "\"}");
	}
}
