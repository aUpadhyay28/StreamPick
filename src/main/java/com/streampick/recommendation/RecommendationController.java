package com.streampick.recommendation;

import java.util.List;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.streampick.recommendation.RecommendationService.RecommendationResponse;
import com.streampick.security.AuthUser;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@Tag(name = "Recommendations", description = "Personalized picks from your ratings and watchlist")
public class RecommendationController {

	private final RecommendationService recommendationService;

	public RecommendationController(RecommendationService recommendationService) {
		this.recommendationService = recommendationService;
	}

	@GetMapping("/api/recommendations")
	@Operation(summary = "Titles you have not rated or saved, best match first (limit 1-50)")
	public List<RecommendationResponse> recommend(@AuthenticationPrincipal AuthUser user,
			@RequestParam(defaultValue = "10") int limit) {
		return recommendationService.recommend(user.id(), limit);
	}
}
