package com.streampick.content;

import java.util.Set;
import java.util.TreeSet;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class ContentDtos {

	private ContentDtos() {
	}

	public record ContentRequest(@NotBlank @Size(max = 200) String title, @Size(max = 2000) String description,
			@NotNull ContentType type, @Min(1888) @Max(2100) Integer releaseYear,
			@NotEmpty @Size(max = 5) Set<Genre> genres) {
	}

	public record ContentResponse(Long id, String title, String description, ContentType type, Integer releaseYear,
			Set<Genre> genres, double averageRating, int ratingCount) {

		public static ContentResponse from(Content c) {
			return new ContentResponse(c.getId(), c.getTitle(), c.getDescription(), c.getType(), c.getReleaseYear(),
					new TreeSet<>(c.getGenres()), Math.round(c.averageRating() * 100) / 100.0, c.getRatingCount());
		}
	}
}
