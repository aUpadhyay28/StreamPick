package com.streampick.recommendation;

import static com.streampick.content.ContentFixtures.content;
import static com.streampick.content.Genre.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.streampick.content.Content;
import com.streampick.content.ContentRepository;
import com.streampick.rating.Rating;
import com.streampick.rating.RatingRepository;
import com.streampick.recommendation.RecommendationService.RecommendationResponse;
import com.streampick.watchlist.WatchlistItem;
import com.streampick.watchlist.WatchlistRepository;

@ExtendWith(MockitoExtension.class)
class RecommendationServiceTest {

	private static final long USER_ID = 7L;

	@Mock
	private ContentRepository contents;

	@Mock
	private RatingRepository ratings;

	@Mock
	private WatchlistRepository watchlist;

	@InjectMocks
	private RecommendationService service;

	private final Content ratedSciFi = content(1, "Rated Sci-Fi", 0, 0, SCI_FI);
	private final Content savedThriller = content(2, "Saved Thriller", 0, 0, THRILLER);
	private final Content unseenSciFiThriller = content(3, "Unseen Sci-Fi Thriller", 0, 0, SCI_FI, THRILLER);
	private final Content unseenComedy = content(4, "Unseen Comedy", 0, 0, COMEDY);

	@Test
	void recommendsOnlyUnseenTitlesAndExplainsWhy() {
		when(ratings.findAllByUserId(USER_ID)).thenReturn(List.of(new Rating(null, ratedSciFi, 5)));
		when(watchlist.findAllByUserId(USER_ID)).thenReturn(List.of(new WatchlistItem(null, savedThriller)));
		when(contents.findAll()).thenReturn(List.of(ratedSciFi, savedThriller, unseenSciFiThriller, unseenComedy));

		List<RecommendationResponse> result = service.recommend(USER_ID, 10);

		assertThat(result).extracting(r -> r.content().id()).containsExactly(3L, 4L);
		assertThat(result.get(0).reason()).isEqualTo("Because you like Sci-Fi, Thriller");
		assertThat(result.get(1).reason()).isEqualTo("Popular on StreamPick");
	}

	@Test
	void newUserGetsPopularPicks() {
		when(ratings.findAllByUserId(USER_ID)).thenReturn(List.of());
		when(watchlist.findAllByUserId(USER_ID)).thenReturn(List.of());
		when(contents.findAll()).thenReturn(List.of(unseenComedy, unseenSciFiThriller));

		assertThat(service.recommend(USER_ID, 10)).hasSize(2)
			.allSatisfy(r -> assertThat(r.reason()).isEqualTo("Popular on StreamPick"));
	}

	@Test
	void clampsTheLimit() {
		when(ratings.findAllByUserId(USER_ID)).thenReturn(List.of());
		when(watchlist.findAllByUserId(USER_ID)).thenReturn(List.of());
		when(contents.findAll()).thenReturn(List.of(unseenComedy, unseenSciFiThriller));

		assertThat(service.recommend(USER_ID, 0)).hasSize(1);
	}

	@Test
	void catalogMeanFallsBackWhenNothingIsRated() {
		assertThat(RecommendationService.catalogMean(List.of(unseenComedy))).isEqualTo(3.0);
		assertThat(RecommendationService.catalogMean(List.of(content(9, "A", 9, 2, DRAMA), content(10, "B", 3, 1, DRAMA))))
			.isEqualTo(4.0);
	}
}
