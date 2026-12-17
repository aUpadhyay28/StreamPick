package com.streampick.rating;

import java.time.Instant;

import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.streampick.common.NotFoundException;
import com.streampick.common.PageResponse;
import com.streampick.content.Content;
import com.streampick.content.ContentRepository;
import com.streampick.user.UserRepository;

@Service
public class RatingService {

	public record RatingResponse(Long contentId, String title, int score, Instant ratedAt) {
		static RatingResponse from(Rating rating) {
			return new RatingResponse(rating.getContent().getId(), rating.getContent().getTitle(), rating.getScore(),
					rating.getRatedAt());
		}
	}

	private final RatingRepository ratings;

	private final ContentRepository contents;

	private final UserRepository users;

	public RatingService(RatingRepository ratings, ContentRepository contents, UserRepository users) {
		this.ratings = ratings;
		this.contents = contents;
		this.users = users;
	}

	/** Creates the user's rating for a title, or changes it if they already rated it. */
	@Transactional
	public RatingResponse rate(Long userId, Long contentId, int score) {
		Content content = contents.findById(contentId)
			.orElseThrow(() -> new NotFoundException("Content " + contentId + " not found"));
		Rating rating = ratings.findByUserIdAndContentId(userId, contentId).orElse(null);
		if (rating == null) {
			rating = ratings.saveAndFlush(new Rating(users.getReferenceById(userId), content, score));
			contents.adjustRating(contentId, score, 1);
		}
		else {
			int delta = score - rating.getScore();
			rating.setScore(score);
			ratings.saveAndFlush(rating);
			contents.adjustRating(contentId, delta, 0);
		}
		return RatingResponse.from(rating);
	}

	@Transactional
	public void remove(Long userId, Long contentId) {
		Rating rating = ratings.findByUserIdAndContentId(userId, contentId)
			.orElseThrow(() -> new NotFoundException("You have not rated this title"));
		ratings.delete(rating);
		contents.adjustRating(contentId, -rating.getScore(), -1);
	}

	@Transactional(readOnly = true)
	public PageResponse<RatingResponse> mine(Long userId, Pageable pageable) {
		return PageResponse.of(ratings.findByUserId(userId, pageable), RatingResponse::from);
	}
}
