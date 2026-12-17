package com.streampick.watchlist;

import java.time.Instant;

import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.streampick.common.ConflictException;
import com.streampick.common.NotFoundException;
import com.streampick.common.PageResponse;
import com.streampick.content.Content;
import com.streampick.content.ContentDtos.ContentResponse;
import com.streampick.content.ContentRepository;
import com.streampick.user.UserRepository;

@Service
public class WatchlistService {

	public record WatchlistItemResponse(ContentResponse content, Instant addedAt) {
		static WatchlistItemResponse from(WatchlistItem item) {
			return new WatchlistItemResponse(ContentResponse.from(item.getContent()), item.getAddedAt());
		}
	}

	private final WatchlistRepository watchlist;

	private final ContentRepository contents;

	private final UserRepository users;

	public WatchlistService(WatchlistRepository watchlist, ContentRepository contents, UserRepository users) {
		this.watchlist = watchlist;
		this.contents = contents;
		this.users = users;
	}

	@Transactional(readOnly = true)
	public PageResponse<WatchlistItemResponse> list(Long userId, Pageable pageable) {
		return PageResponse.of(watchlist.findByUserId(userId, pageable), WatchlistItemResponse::from);
	}

	@Transactional
	public WatchlistItemResponse add(Long userId, Long contentId) {
		Content content = contents.findById(contentId)
			.orElseThrow(() -> new NotFoundException("Content " + contentId + " not found"));
		if (watchlist.existsByUserIdAndContentId(userId, contentId)) {
			throw new ConflictException("Already in your watchlist");
		}
		WatchlistItem item = watchlist.save(new WatchlistItem(users.getReferenceById(userId), content));
		return WatchlistItemResponse.from(item);
	}

	@Transactional
	public void remove(Long userId, Long contentId) {
		WatchlistItem item = watchlist.findByUserIdAndContentId(userId, contentId)
			.orElseThrow(() -> new NotFoundException("Not in your watchlist"));
		watchlist.delete(item);
	}
}
