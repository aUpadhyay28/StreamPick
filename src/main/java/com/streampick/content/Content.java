package com.streampick.content;

import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

/**
 * A movie or series in the catalog. The rating sum and count are kept on the row (updated atomically by
 * {@link ContentRepository#adjustRating}) so the catalog can show averages without aggregating ratings.
 */
@Entity
@Table(name = "content", indexes = @Index(name = "idx_content_title", columnList = "title"))
public class Content {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, length = 200)
	private String title;

	@Column(length = 2000)
	private String description;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private ContentType type;

	private Integer releaseYear;

	@ElementCollection(fetch = FetchType.EAGER)
	@CollectionTable(name = "content_genres", joinColumns = @JoinColumn(name = "content_id"))
	@Enumerated(EnumType.STRING)
	@Column(name = "genre", length = 30, nullable = false)
	private Set<Genre> genres = new HashSet<>();

	@Column(nullable = false)
	private long ratingSum;

	@Column(nullable = false)
	private int ratingCount;

	@Column(nullable = false, updatable = false)
	private Instant createdAt;

	protected Content() {
	}

	public Content(String title, String description, ContentType type, Integer releaseYear, Set<Genre> genres) {
		update(title, description, type, releaseYear, genres);
	}

	public final void update(String title, String description, ContentType type, Integer releaseYear,
			Set<Genre> genres) {
		this.title = title;
		this.description = description;
		this.type = type;
		this.releaseYear = releaseYear;
		this.genres.clear();
		this.genres.addAll(genres);
	}

	@PrePersist
	void onCreate() {
		createdAt = Instant.now();
	}

	public double averageRating() {
		return ratingCount == 0 ? 0.0 : (double) ratingSum / ratingCount;
	}

	public Long getId() {
		return id;
	}

	public String getTitle() {
		return title;
	}

	public String getDescription() {
		return description;
	}

	public ContentType getType() {
		return type;
	}

	public Integer getReleaseYear() {
		return releaseYear;
	}

	public Set<Genre> getGenres() {
		return genres;
	}

	public long getRatingSum() {
		return ratingSum;
	}

	public int getRatingCount() {
		return ratingCount;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	/** For tests and seed data that need fixed rating statistics. */
	void setRatingStats(long ratingSum, int ratingCount) {
		this.ratingSum = ratingSum;
		this.ratingCount = ratingCount;
	}

	void setId(Long id) {
		this.id = id;
	}
}
