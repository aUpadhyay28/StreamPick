package com.streampick.content;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.springframework.data.jpa.domain.Specification;

/** Builds the catalog search query from optional filters; a filter left out adds no condition. */
public final class ContentSpecifications {

	private ContentSpecifications() {
	}

	public static Specification<Content> matching(ContentSearch search) {
		List<Specification<Content>> specs = new ArrayList<>();
		if (search.q() != null && !search.q().isBlank()) {
			specs.add(titleContains(search.q().trim()));
		}
		if (search.genre() != null) {
			specs.add(hasGenre(search.genre()));
		}
		if (search.type() != null) {
			specs.add((root, query, cb) -> cb.equal(root.get("type"), search.type()));
		}
		if (search.yearFrom() != null) {
			specs.add((root, query, cb) -> cb.greaterThanOrEqualTo(root.get("releaseYear"), search.yearFrom()));
		}
		if (search.yearTo() != null) {
			specs.add((root, query, cb) -> cb.lessThanOrEqualTo(root.get("releaseYear"), search.yearTo()));
		}
		return Specification.allOf(specs);
	}

	static Specification<Content> titleContains(String text) {
		String escaped = text.toLowerCase(Locale.ROOT).replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
		return (root, query, cb) -> cb.like(cb.lower(root.get("title")), "%" + escaped + "%", '\\');
	}

	static Specification<Content> hasGenre(Genre genre) {
		return (root, query, cb) -> cb.isMember(genre, root.get("genres"));
	}
}
