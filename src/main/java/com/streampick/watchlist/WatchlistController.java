package com.streampick.watchlist;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.streampick.common.PageResponse;
import com.streampick.security.AuthUser;
import com.streampick.watchlist.WatchlistService.WatchlistItemResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/watchlist")
@Tag(name = "Watchlist", description = "The current user's saved titles")
public class WatchlistController {

	private final WatchlistService watchlistService;

	public WatchlistController(WatchlistService watchlistService) {
		this.watchlistService = watchlistService;
	}

	@GetMapping
	@Operation(summary = "List my watchlist, newest first")
	public PageResponse<WatchlistItemResponse> list(@AuthenticationPrincipal AuthUser user,
			@PageableDefault(size = 20, sort = "addedAt", direction = Sort.Direction.DESC) Pageable pageable) {
		return watchlistService.list(user.id(), pageable);
	}

	@PutMapping("/{contentId}")
	@ResponseStatus(HttpStatus.CREATED)
	@Operation(summary = "Add a title to my watchlist")
	public WatchlistItemResponse add(@AuthenticationPrincipal AuthUser user, @PathVariable Long contentId) {
		return watchlistService.add(user.id(), contentId);
	}

	@DeleteMapping("/{contentId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Operation(summary = "Remove a title from my watchlist")
	public void remove(@AuthenticationPrincipal AuthUser user, @PathVariable Long contentId) {
		watchlistService.remove(user.id(), contentId);
	}
}
