package com.streampick.recommendation;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.streampick.content.Content;
import com.streampick.content.Genre;

/**
 * Content-based recommender, kept free of Spring and the database so it is easy to test.
 *
 * <ol>
 * <li>Build a genre-preference vector for the user. Each signal (a rating or a watchlist entry) adds its weight to
 * the genres of that title, split evenly across them, so a title with five genres does not count five times. A 5-star
 * rating adds +2, a 1-star rating adds -2 (disliked genres are pushed down), a watchlist entry adds +1.</li>
 * <li>Score each unseen title by the cosine similarity between that vector and the title's genres, blended with
 * its quality: a Bayesian average rating that pulls titles with few ratings toward the catalog mean, so one 5-star
 * rating does not beat a hundred 4.5-star ratings.</li>
 * <li>With no usable signals (a new user), or when not enough titles match, fall back to the best-rated
 * titles.</li>
 * </ol>
 */
public final class ContentBasedRecommender {

	/** How much the genre match counts against quality, out of 1. */
	static final double SIMILARITY_WEIGHT = 0.75;

	/** How many "virtual" ratings at the catalog mean every title starts with. */
	static final int PRIOR_RATINGS = 5;

	/** A piece of evidence about the user's taste: the genres of one title and how much they liked it. */
	public record Signal(Set<Genre> genres, double weight) {
	}

	/** A recommended title, its score in [0, 1], and the liked genres it matched (empty for popular picks). */
	public record Scored(Content content, double score, List<Genre> matchedGenres) {
	}

	public List<Scored> recommend(List<Signal> signals, Collection<Content> candidates, double catalogMean,
			int limit) {
		Map<Genre, Double> profile = buildProfile(signals);
		double norm = Math.sqrt(profile.values().stream().mapToDouble(v -> v * v).sum());
		boolean hasPositiveTaste = profile.values().stream().anyMatch(v -> v > 0);

		List<Scored> personal = new ArrayList<>();
		if (hasPositiveTaste) {
			for (Content content : candidates) {
				double similarity = cosine(profile, norm, content.getGenres());
				if (similarity > 0) {
					double score = SIMILARITY_WEIGHT * similarity
							+ (1 - SIMILARITY_WEIGHT) * quality(content, catalogMean);
					personal.add(new Scored(content, score, likedGenres(profile, content.getGenres())));
				}
			}
			personal.sort(byScoreThenId());
		}

		List<Scored> result = new ArrayList<>(personal.subList(0, Math.min(limit, personal.size())));
		if (result.size() < limit) {
			Set<Long> taken = new HashSet<>();
			result.forEach(s -> taken.add(s.content().getId()));
			candidates.stream()
				.filter(c -> !taken.contains(c.getId()))
				.map(c -> new Scored(c, quality(c, catalogMean), List.of()))
				.sorted(byScoreThenId())
				.limit(limit - result.size())
				.forEach(result::add);
		}
		return result;
	}

	static Map<Genre, Double> buildProfile(List<Signal> signals) {
		Map<Genre, Double> profile = new EnumMap<>(Genre.class);
		for (Signal signal : signals) {
			if (signal.genres().isEmpty() || signal.weight() == 0) {
				continue;
			}
			double share = signal.weight() / signal.genres().size();
			for (Genre genre : signal.genres()) {
				profile.merge(genre, share, Double::sum);
			}
		}
		return profile;
	}

	/** Cosine similarity between the preference vector and the title's 0/1 genre vector. */
	static double cosine(Map<Genre, Double> profile, double profileNorm, Set<Genre> genres) {
		if (genres.isEmpty() || profileNorm == 0) {
			return 0;
		}
		double dot = 0;
		for (Genre genre : genres) {
			dot += profile.getOrDefault(genre, 0.0);
		}
		return dot / (profileNorm * Math.sqrt(genres.size()));
	}

	/** Bayesian average rating, scaled from the 1-5 star range to [0, 1]. */
	static double quality(Content content, double catalogMean) {
		double bayesian = (PRIOR_RATINGS * catalogMean + content.getRatingSum())
				/ (PRIOR_RATINGS + content.getRatingCount());
		return (bayesian - 1) / 4;
	}

	private static List<Genre> likedGenres(Map<Genre, Double> profile, Set<Genre> genres) {
		return genres.stream()
			.filter(g -> profile.getOrDefault(g, 0.0) > 0)
			.sorted(Comparator.comparingDouble((Genre g) -> profile.get(g)).reversed().thenComparing(Enum::ordinal))
			.toList();
	}

	private static Comparator<Scored> byScoreThenId() {
		return Comparator.comparingDouble(Scored::score)
			.reversed()
			.thenComparing(s -> s.content().getId(), Comparator.nullsLast(Comparator.naturalOrder()));
	}
}
