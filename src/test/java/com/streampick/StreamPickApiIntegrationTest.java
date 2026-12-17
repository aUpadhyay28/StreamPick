package com.streampick;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.jayway.jsonpath.JsonPath;

/** Exercises the real HTTP API end to end: security, validation, persistence and recommendations. */
@SpringBootTest
@AutoConfigureMockMvc
class StreamPickApiIntegrationTest {

	@Autowired
	private MockMvc mvc;

	private String register() throws Exception {
		String email = "user-" + UUID.randomUUID() + "@example.com";
		String body = mvc
			.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
				.content("{\"email\":\"" + email + "\",\"password\":\"password123\",\"displayName\":\"Test User\"}"))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.user.role").value("USER"))
			.andReturn()
			.getResponse()
			.getContentAsString();
		return JsonPath.read(body, "$.token");
	}

	private String adminToken() throws Exception {
		String body = mvc
			.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
				.content("{\"email\":\"admin@streampick.dev\",\"password\":\"change-me-admin\"}"))
			.andExpect(status().isOk())
			.andReturn()
			.getResponse()
			.getContentAsString();
		return JsonPath.read(body, "$.token");
	}

	private Integer idOf(String title) throws Exception {
		String body = mvc.perform(get("/api/content").param("q", title))
			.andReturn()
			.getResponse()
			.getContentAsString();
		return JsonPath.read(body, "$.content[0].id");
	}

	private static MockHttpServletRequestBuilder auth(MockHttpServletRequestBuilder request, String token) {
		return request.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
	}

	private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) {
		return request.contentType(MediaType.APPLICATION_JSON).content(body);
	}

	@Test
	void catalogIsPublicAndSearchable() throws Exception {
		mvc.perform(get("/api/content").param("genre", "SCI_FI").param("size", "3").param("sort", "releaseYear,desc"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.size").value(3))
			.andExpect(jsonPath("$.totalElements").value(greaterThan(3)))
			.andExpect(jsonPath("$.content[0].genres", hasItem("SCI_FI")));

		mvc.perform(get("/api/content").param("genre", "NOT_A_GENRE")).andExpect(status().isBadRequest());
		mvc.perform(get("/api/content").param("sort", "noSuchField")).andExpect(status().isBadRequest());
		mvc.perform(get("/api/content/999999")).andExpect(status().isNotFound());
	}

	@Test
	void personalEndpointsNeedAValidToken() throws Exception {
		mvc.perform(get("/api/watchlist")).andExpect(status().isUnauthorized());
		mvc.perform(auth(get("/api/recommendations"), "garbage")).andExpect(status().isUnauthorized());
	}

	@Test
	void registrationIsValidated() throws Exception {
		mvc.perform(json(post("/api/auth/register"), "{\"email\":\"not-an-email\",\"password\":\"short\",\"displayName\":\"\"}"))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.errors.email").exists())
			.andExpect(jsonPath("$.errors.password").exists())
			.andExpect(jsonPath("$.errors.displayName").exists());

		mvc.perform(json(post("/api/auth/register"),
				"{\"email\":\"admin@streampick.dev\",\"password\":\"password123\",\"displayName\":\"Copycat\"}"))
			.andExpect(status().isConflict());

		mvc.perform(json(post("/api/auth/login"), "{\"email\":\"admin@streampick.dev\",\"password\":\"wrong-password\"}"))
			.andExpect(status().isUnauthorized());
	}

	@Test
	void onlyAdminsCanManageTheCatalog() throws Exception {
		String newTitle = "{\"title\":\"Test Title\",\"type\":\"MOVIE\",\"releaseYear\":2024,\"genres\":[\"DRAMA\"]}";

		mvc.perform(auth(json(post("/api/content"), newTitle), register())).andExpect(status().isForbidden());

		String admin = adminToken();
		String created = mvc.perform(auth(json(post("/api/content"), newTitle), admin))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.ratingCount").value(0))
			.andReturn()
			.getResponse()
			.getContentAsString();
		Integer id = JsonPath.read(created, "$.id");

		mvc.perform(auth(json(put("/api/content/" + id), newTitle.replace("Test Title", "Renamed")), admin))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.title").value("Renamed"));
		mvc.perform(auth(json(post("/api/content"), "{\"title\":\"\",\"type\":\"MOVIE\",\"genres\":[]}"), admin))
			.andExpect(status().isBadRequest());
		mvc.perform(auth(delete("/api/content/" + id), admin)).andExpect(status().isNoContent());
		mvc.perform(get("/api/content/" + id)).andExpect(status().isNotFound());
	}

	@Test
	void ratingsUpdateAveragesAndDriveRecommendations() throws Exception {
		String token = register();
		Integer interstellar = idOf("Interstellar");
		Integer arrival = idOf("Arrival");
		Integer theOffice = idOf("The Office");

		mvc.perform(auth(json(put("/api/content/" + interstellar + "/rating"), "{\"score\":5}"), token))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.score").value(5));
		mvc.perform(auth(json(put("/api/content/" + interstellar + "/rating"), "{\"score\":6}"), token))
			.andExpect(status().isBadRequest());
		mvc.perform(auth(json(put("/api/content/" + theOffice + "/rating"), "{\"score\":1}"), token))
			.andExpect(status().isOk());
		mvc.perform(auth(put("/api/watchlist/" + arrival), token)).andExpect(status().isCreated());
		mvc.perform(auth(put("/api/watchlist/" + arrival), token)).andExpect(status().isConflict());

		mvc.perform(auth(get("/api/ratings/me"), token))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.totalElements").value(2));
		mvc.perform(auth(get("/api/watchlist"), token))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.content[0].content.title").value("Arrival"));

		mvc.perform(auth(get("/api/recommendations").param("limit", "5"), token))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.length()").value(5))
			.andExpect(jsonPath("$[0].reason", containsString("Sci-Fi")))
			.andExpect(jsonPath("$[*].content.id", not(hasItem(interstellar))))
			.andExpect(jsonPath("$[*].content.id", not(hasItem(arrival))))
			.andExpect(jsonPath("$[*].content.id", not(hasItem(theOffice))));

		mvc.perform(auth(delete("/api/content/" + interstellar + "/rating"), token)).andExpect(status().isNoContent());
		mvc.perform(auth(delete("/api/content/" + interstellar + "/rating"), token)).andExpect(status().isNotFound());
	}

	@Test
	void changingARatingDoesNotCountItTwice() throws Exception {
		String token = register();
		Integer coco = idOf("Coco");
		String before = mvc.perform(get("/api/content/" + coco)).andReturn().getResponse().getContentAsString();
		int countBefore = JsonPath.read(before, "$.ratingCount");

		mvc.perform(auth(json(put("/api/content/" + coco + "/rating"), "{\"score\":2}"), token));
		mvc.perform(auth(json(put("/api/content/" + coco + "/rating"), "{\"score\":4}"), token));

		mvc.perform(get("/api/content/" + coco)).andExpect(jsonPath("$.ratingCount").value(countBefore + 1));
	}

	@Test
	void apiDocsArePublic() throws Exception {
		mvc.perform(get("/v3/api-docs"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.info.title").value("StreamPick API"));
	}
}
