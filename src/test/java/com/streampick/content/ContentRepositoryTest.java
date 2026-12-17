package com.streampick.content;

import static com.streampick.content.Genre.*;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

@DataJpaTest
class ContentRepositoryTest {

	@Autowired
	private ContentRepository contents;

	@Autowired
	private TestEntityManager entityManager;

	@BeforeEach
	void catalog() {
		contents.save(new Content("Space Saga", null, ContentType.MOVIE, 2014, Set.of(SCI_FI, ADVENTURE)));
		contents.save(new Content("Space Comedy", null, ContentType.SERIES, 2020, Set.of(SCI_FI, COMEDY)));
		contents.save(new Content("Quiet Drama", null, ContentType.MOVIE, 2005, Set.of(DRAMA)));
		contents.save(new Content("100% Real_Story", null, ContentType.MOVIE, 2018, Set.of(DOCUMENTARY)));
	}

	private Page<Content> search(ContentSearch search) {
		return contents.findAll(ContentSpecifications.matching(search), PageRequest.of(0, 10, Sort.by("title")));
	}

	@Test
	void noFiltersReturnsEverything() {
		assertThat(search(new ContentSearch(null, null, null, null, null)).getTotalElements()).isEqualTo(4);
	}

	@Test
	void combinesTitleGenreTypeAndYearFilters() {
		assertThat(search(new ContentSearch("space", SCI_FI, null, null, null))).extracting(Content::getTitle)
			.containsExactly("Space Comedy", "Space Saga");
		assertThat(search(new ContentSearch(null, SCI_FI, ContentType.MOVIE, null, null)))
			.extracting(Content::getTitle)
			.containsExactly("Space Saga");
		assertThat(search(new ContentSearch(null, null, null, 2010, 2019))).extracting(Content::getTitle)
			.containsExactly("100% Real_Story", "Space Saga");
	}

	@Test
	void treatsLikeWildcardsInTheQueryAsPlainText() {
		assertThat(search(new ContentSearch("%", null, null, null, null))).extracting(Content::getTitle)
			.containsExactly("100% Real_Story");
		assertThat(search(new ContentSearch("e_s", null, null, null, null))).isEmpty();
	}

	@Test
	void paginates() {
		Page<Content> page = contents.findAll(ContentSpecifications.matching(new ContentSearch(null, null, null, null, null)),
				PageRequest.of(1, 3, Sort.by("title")));

		assertThat(page.getTotalPages()).isEqualTo(2);
		assertThat(page.getContent()).extracting(Content::getTitle).containsExactly("Space Saga");
	}

	@Test
	void adjustsRatingTotalsInPlace() {
		Long id = search(new ContentSearch("Quiet", null, null, null, null)).getContent().get(0).getId();

		contents.adjustRating(id, 4, 1);
		contents.adjustRating(id, 2, 1);
		contents.adjustRating(id, 1, 0);
		entityManager.clear();

		Content reloaded = contents.findById(id).orElseThrow();
		assertThat(reloaded.getRatingSum()).isEqualTo(7);
		assertThat(reloaded.getRatingCount()).isEqualTo(2);
		assertThat(reloaded.averageRating()).isEqualTo(3.5);
	}
}
