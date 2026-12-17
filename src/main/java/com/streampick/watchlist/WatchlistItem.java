package com.streampick.watchlist;

import java.time.Instant;

import com.streampick.content.Content;
import com.streampick.user.User;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "watchlist_items",
		uniqueConstraints = @UniqueConstraint(name = "uk_watchlist_user_content", columnNames = { "user_id", "content_id" }))
public class WatchlistItem {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "user_id")
	private User user;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "content_id")
	private Content content;

	@Column(nullable = false, updatable = false)
	private Instant addedAt;

	protected WatchlistItem() {
	}

	public WatchlistItem(User user, Content content) {
		this.user = user;
		this.content = content;
	}

	@PrePersist
	void onCreate() {
		addedAt = Instant.now();
	}

	public Long getId() {
		return id;
	}

	public User getUser() {
		return user;
	}

	public Content getContent() {
		return content;
	}

	public Instant getAddedAt() {
		return addedAt;
	}
}
