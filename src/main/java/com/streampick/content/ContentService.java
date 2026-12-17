package com.streampick.content;

import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.streampick.common.NotFoundException;
import com.streampick.common.PageResponse;
import com.streampick.content.ContentDtos.ContentRequest;
import com.streampick.content.ContentDtos.ContentResponse;
import com.streampick.rating.RatingRepository;
import com.streampick.watchlist.WatchlistRepository;

@Service
public class ContentService {

	private final ContentRepository contents;

	private final RatingRepository ratings;

	private final WatchlistRepository watchlist;

	public ContentService(ContentRepository contents, RatingRepository ratings, WatchlistRepository watchlist) {
		this.contents = contents;
		this.ratings = ratings;
		this.watchlist = watchlist;
	}

	@Transactional(readOnly = true)
	public PageResponse<ContentResponse> search(ContentSearch search, Pageable pageable) {
		return PageResponse.of(contents.findAll(ContentSpecifications.matching(search), pageable),
				ContentResponse::from);
	}

	@Transactional(readOnly = true)
	public ContentResponse get(Long id) {
		return ContentResponse.from(find(id));
	}

	@Transactional
	public ContentResponse create(ContentRequest request) {
		Content content = new Content(request.title().trim(), request.description(), request.type(),
				request.releaseYear(), request.genres());
		return ContentResponse.from(contents.save(content));
	}

	@Transactional
	public ContentResponse update(Long id, ContentRequest request) {
		Content content = find(id);
		content.update(request.title().trim(), request.description(), request.type(), request.releaseYear(),
				request.genres());
		return ContentResponse.from(content);
	}

	@Transactional
	public void delete(Long id) {
		Content content = find(id);
		ratings.deleteByContentId(id);
		watchlist.deleteByContentId(id);
		contents.delete(content);
	}

	Content find(Long id) {
		return contents.findById(id).orElseThrow(() -> new NotFoundException("Content " + id + " not found"));
	}
}
