package com.streampick.content;

import java.util.Set;

/** Builds catalog entries with a fixed id and rating totals, for tests outside the database. */
public final class ContentFixtures {

	private ContentFixtures() {
	}

	public static Content content(long id, String title, long ratingSum, int ratingCount, Genre... genres) {
		Content content = new Content(title, null, ContentType.MOVIE, 2020, Set.of(genres));
		content.setId(id);
		content.setRatingStats(ratingSum, ratingCount);
		return content;
	}
}
