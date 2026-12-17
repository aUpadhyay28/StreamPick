package com.streampick.rating;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.streampick.common.PageResponse;
import com.streampick.rating.RatingService.RatingResponse;
import com.streampick.security.AuthUser;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

@RestController
@Tag(name = "Ratings", description = "Rate titles from 1 to 5 stars")
public class RatingController {

	public record RatingRequest(@NotNull @Min(1) @Max(5) Integer score) {
	}

	private final RatingService ratingService;

	public RatingController(RatingService ratingService) {
		this.ratingService = ratingService;
	}

	@PutMapping("/api/content/{contentId}/rating")
	@Operation(summary = "Rate a title, or change my rating")
	public RatingResponse rate(@AuthenticationPrincipal AuthUser user, @PathVariable Long contentId,
			@Valid @RequestBody RatingRequest request) {
		return ratingService.rate(user.id(), contentId, request.score());
	}

	@DeleteMapping("/api/content/{contentId}/rating")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Operation(summary = "Remove my rating")
	public void remove(@AuthenticationPrincipal AuthUser user, @PathVariable Long contentId) {
		ratingService.remove(user.id(), contentId);
	}

	@GetMapping("/api/ratings/me")
	@Operation(summary = "List my ratings, newest first")
	public PageResponse<RatingResponse> mine(@AuthenticationPrincipal AuthUser user,
			@PageableDefault(size = 20, sort = "ratedAt", direction = Sort.Direction.DESC) Pageable pageable) {
		return ratingService.mine(user.id(), pageable);
	}
}
