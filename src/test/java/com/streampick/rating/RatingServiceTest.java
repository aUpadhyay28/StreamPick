package com.streampick.rating;

import static com.streampick.content.ContentFixtures.content;
import static com.streampick.content.Genre.DRAMA;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.streampick.common.NotFoundException;
import com.streampick.content.Content;
import com.streampick.content.ContentRepository;
import com.streampick.rating.RatingService.RatingResponse;
import com.streampick.user.UserRepository;

@ExtendWith(MockitoExtension.class)
class RatingServiceTest {

	@Mock
	private RatingRepository ratings;

	@Mock
	private ContentRepository contents;

	@Mock
	private UserRepository users;

	@InjectMocks
	private RatingService service;

	private final Content film = content(42, "Film", 0, 0, DRAMA);

	@Test
	void firstRatingAddsScoreAndCount() {
		when(contents.findById(42L)).thenReturn(Optional.of(film));
		when(ratings.findByUserIdAndContentId(1L, 42L)).thenReturn(Optional.empty());
		when(ratings.saveAndFlush(any(Rating.class))).thenAnswer(inv -> inv.getArgument(0));

		RatingResponse response = service.rate(1L, 42L, 4);

		assertThat(response.score()).isEqualTo(4);
		assertThat(response.contentId()).isEqualTo(42L);
		verify(contents).adjustRating(42L, 4, 1);
	}

	@Test
	void changingARatingAdjustsOnlyTheDifference() {
		Rating existing = new Rating(null, film, 2);
		when(contents.findById(42L)).thenReturn(Optional.of(film));
		when(ratings.findByUserIdAndContentId(1L, 42L)).thenReturn(Optional.of(existing));

		service.rate(1L, 42L, 5);

		assertThat(existing.getScore()).isEqualTo(5);
		verify(contents).adjustRating(42L, 3, 0);
	}

	@Test
	void removingARatingSubtractsIt() {
		when(ratings.findByUserIdAndContentId(1L, 42L)).thenReturn(Optional.of(new Rating(null, film, 3)));

		service.remove(1L, 42L);

		verify(contents).adjustRating(42L, -3, -1);
	}

	@Test
	void ratingUnknownContentFails() {
		when(contents.findById(99L)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> service.rate(1L, 99L, 3)).isInstanceOf(NotFoundException.class);
		verify(contents, never()).adjustRating(anyLong(), anyLong(), anyInt());
	}

	@Test
	void removingAMissingRatingFails() {
		when(ratings.findByUserIdAndContentId(1L, 42L)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> service.remove(1L, 42L)).isInstanceOf(NotFoundException.class);
	}
}
