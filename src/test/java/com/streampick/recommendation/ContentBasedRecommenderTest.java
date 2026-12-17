package com.streampick.recommendation;

import static com.streampick.content.ContentFixtures.content;
import static com.streampick.content.Genre.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.streampick.content.Content;
import com.streampick.content.Genre;
import com.streampick.recommendation.ContentBasedRecommender.Scored;
import com.streampick.recommendation.ContentBasedRecommender.Signal;

class ContentBasedRecommenderTest {

	private final ContentBasedRecommender recommender = new ContentBasedRecommender();

	private final Content sciFi = content(1, "Space Saga", 0, 0, SCI_FI, ADVENTURE);
	private final Content sciFiThriller = content(2, "Time Loop", 0, 0, SCI_FI, THRILLER);
	private final Content comedy = content(3, "Office Fun", 0, 0, COMEDY);
	private final Content romance = content(4, "Summer Love", 0, 0, ROMANCE, COMEDY);

	@Test
	void ranksTitlesMatchingLikedGenresFirst() {
		List<Signal> signals = List.of(new Signal(Set.of(SCI_FI), 2), new Signal(Set.of(THRILLER), 1));

		List<Scored> result = recommender.recommend(signals, List.of(comedy, sciFi, sciFiThriller), 3.0, 2);

		assertThat(result).extracting(s -> s.content().getTitle()).containsExactly("Time Loop", "Space Saga");
		assertThat(result.get(0).matchedGenres()).containsExactly(SCI_FI, THRILLER);
	}

	@Test
	void dislikedGenresPushTitlesDown() {
		List<Signal> signals = List.of(new Signal(Set.of(SCI_FI), 2), new Signal(Set.of(COMEDY), -2));

		List<Scored> result = recommender.recommend(signals, List.of(comedy, romance, sciFi), 3.0, 3);

		// Only the sci-fi title matches; the rest are back-filled by quality, not by taste.
		assertThat(result.get(0).content()).isSameAs(sciFi);
		assertThat(result.subList(1, 3)).allSatisfy(s -> assertThat(s.matchedGenres()).isEmpty());
	}

	@Test
	void newUserGetsBestRatedTitlesWithBayesianSmoothing() {
		Content oneLuckyRating = content(10, "One Rating", 5, 1, DRAMA); // 5.0 from a single vote
		Content provenFavourite = content(11, "Crowd Pleaser", 450, 100, DRAMA); // 4.5 from 100 votes
		Content weak = content(12, "Weak", 200, 100, DRAMA); // 2.0

		List<Scored> result = recommender.recommend(List.of(), List.of(oneLuckyRating, weak, provenFavourite), 3.5,
				3);

		assertThat(result).extracting(s -> s.content().getTitle())
			.containsExactly("Crowd Pleaser", "One Rating", "Weak");
		assertThat(result).allSatisfy(s -> assertThat(s.matchedGenres()).isEmpty());
	}

	@Test
	void backfillsWithPopularTitlesWhenTooFewMatch() {
		List<Scored> result = recommender.recommend(List.of(new Signal(Set.of(SCI_FI), 1)),
				List.of(sciFi, comedy, romance), 3.0, 3);

		assertThat(result).hasSize(3);
		assertThat(result).extracting(s -> s.content().getId()).doesNotHaveDuplicates();
		assertThat(result.get(0).content()).isSameAs(sciFi);
	}

	@Test
	void neverReturnsMoreThanTheLimit() {
		assertThat(recommender.recommend(List.of(), List.of(sciFi, comedy, romance, sciFiThriller), 3.0, 2))
			.hasSize(2);
	}

	@Test
	void multiGenreTitlesSplitTheirWeightAcrossGenres() {
		Map<Genre, Double> profile = ContentBasedRecommender
			.buildProfile(List.of(new Signal(Set.of(SCI_FI, DRAMA), 2), new Signal(Set.of(SCI_FI), 1)));

		assertThat(profile).containsEntry(SCI_FI, 2.0).containsEntry(DRAMA, 1.0);
	}

	@Test
	void cosineIsOneForIdenticalDirectionAndZeroForNoOverlap() {
		Map<Genre, Double> profile = Map.of(SCI_FI, 1.0, ACTION, 1.0);
		double norm = Math.sqrt(2);

		assertThat(ContentBasedRecommender.cosine(profile, norm, Set.of(SCI_FI, ACTION))).isCloseTo(1.0,
				within(1e-9));
		assertThat(ContentBasedRecommender.cosine(profile, norm, Set.of(COMEDY))).isZero();
		assertThat(ContentBasedRecommender.cosine(profile, norm, Set.of())).isZero();
	}

	@Test
	void qualityOfAnUnratedTitleIsTheCatalogMean() {
		assertThat(ContentBasedRecommender.quality(content(5, "New", 0, 0, DRAMA), 3.0)).isCloseTo(0.5,
				within(1e-9));
	}
}
