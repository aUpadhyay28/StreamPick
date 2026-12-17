package com.streampick.recommendation;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.streampick.content.Content;
import com.streampick.content.ContentDtos.ContentResponse;
import com.streampick.content.ContentRepository;
import com.streampick.content.Genre;
import com.streampick.rating.Rating;
import com.streampick.rating.RatingRepository;
import com.streampick.recommendation.ContentBasedRecommender.Scored;
import com.streampick.recommendation.ContentBasedRecommender.Signal;
import com.streampick.watchlist.WatchlistItem;
import com.streampick.watchlist.WatchlistRepository;

@Service
public class RecommendationService {

	public record RecommendationResponse(ContentResponse content, double score, String reason) {
	}

	static final int MAX_LIMIT = 50;

	/** Mean rating assumed when nobody has rated anything yet. */
	static final double DEFAULT_MEAN = 3.0;

	private final ContentRepository contents;

	private final RatingRepository ratings;

	private final WatchlistRepository watchlist;

	private final ContentBasedRecommender recommender = new ContentBasedRecommender();

	public RecommendationService(ContentRepository contents, RatingRepository ratings, WatchlistRepository watchlist) {
		this.contents = contents;
		this.ratings = ratings;
		this.watchlist = watchlist;
	}

	/**
	 * Recommends titles the user has neither rated nor saved. Scores the whole catalog in memory, which is fine for
	 * thousands of titles; a large catalog would precompute vectors or narrow candidates first.
	 */
	@Transactional(readOnly = true)
	public List<RecommendationResponse> recommend(Long userId, int limit) {
		int size = Math.clamp(limit, 1, MAX_LIMIT);
		List<Signal> signals = new ArrayList<>();
		Set<Long> seen = new HashSet<>();

		for (Rating rating : ratings.findAllByUserId(userId)) {
			signals.add(new Signal(rating.getContent().getGenres(), rating.getScore() - 3));
			seen.add(rating.getContent().getId());
		}
		for (WatchlistItem item : watchlist.findAllByUserId(userId)) {
			if (seen.add(item.getContent().getId())) {
				signals.add(new Signal(item.getContent().getGenres(), 1.0));
			}
		}

		List<Content> catalog = contents.findAll();
		List<Content> candidates = catalog.stream().filter(c -> !seen.contains(c.getId())).toList();

		return recommender.recommend(signals, candidates, catalogMean(catalog), size)
			.stream()
			.map(RecommendationService::toResponse)
			.toList();
	}

	static double catalogMean(List<Content> catalog) {
		long sum = 0;
		long count = 0;
		for (Content content : catalog) {
			sum += content.getRatingSum();
			count += content.getRatingCount();
		}
		return count == 0 ? DEFAULT_MEAN : (double) sum / count;
	}

	private static RecommendationResponse toResponse(Scored scored) {
		String reason = scored.matchedGenres().isEmpty() ? "Popular on StreamPick"
				: "Because you like " + scored.matchedGenres()
					.stream()
					.limit(3)
					.map(RecommendationService::label)
					.collect(Collectors.joining(", "));
		return new RecommendationResponse(ContentResponse.from(scored.content()),
				Math.round(scored.score() * 1000) / 1000.0, reason);
	}

	private static String label(Genre genre) {
		if (genre == Genre.SCI_FI) {
			return "Sci-Fi";
		}
		String name = genre.name().toLowerCase(Locale.ROOT);
		return Character.toUpperCase(name.charAt(0)) + name.substring(1);
	}
}
