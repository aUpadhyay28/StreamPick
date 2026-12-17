package com.streampick.content;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.streampick.common.PageResponse;
import com.streampick.content.ContentDtos.ContentRequest;
import com.streampick.content.ContentDtos.ContentResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/content")
@Tag(name = "Catalog", description = "Browse and search titles; ADMIN can manage the catalog")
public class ContentController {

	private final ContentService contentService;

	public ContentController(ContentService contentService) {
		this.contentService = contentService;
	}

	@GetMapping
	@Operation(summary = "Search the catalog",
			description = "Filters are optional. Sort by title, releaseYear, ratingCount or createdAt, e.g. sort=releaseYear,desc")
	public PageResponse<ContentResponse> search(@RequestParam(required = false) String q,
			@RequestParam(required = false) Genre genre, @RequestParam(required = false) ContentType type,
			@RequestParam(required = false) Integer yearFrom, @RequestParam(required = false) Integer yearTo,
			@PageableDefault(size = 20, sort = "title", direction = Sort.Direction.ASC) Pageable pageable) {
		return contentService.search(new ContentSearch(q, genre, type, yearFrom, yearTo), pageable);
	}

	@GetMapping("/{id}")
	@Operation(summary = "Get one title")
	public ContentResponse get(@PathVariable Long id) {
		return contentService.get(id);
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasRole('ADMIN')")
	@Operation(summary = "Add a title (ADMIN)")
	public ContentResponse create(@Valid @RequestBody ContentRequest request) {
		return contentService.create(request);
	}

	@PutMapping("/{id}")
	@PreAuthorize("hasRole('ADMIN')")
	@Operation(summary = "Replace a title's details (ADMIN)")
	public ContentResponse update(@PathVariable Long id, @Valid @RequestBody ContentRequest request) {
		return contentService.update(id, request);
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@PreAuthorize("hasRole('ADMIN')")
	@Operation(summary = "Delete a title with its ratings and watchlist entries (ADMIN)")
	public void delete(@PathVariable Long id) {
		contentService.delete(id);
	}
}
