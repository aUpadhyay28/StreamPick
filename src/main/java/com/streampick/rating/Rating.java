package com.streampick.rating;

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
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/** One user's 1-5 star score for one title; a user can rate a title only once (and change it later). */
@Entity
@Table(name = "ratings",
		uniqueConstraints = @UniqueConstraint(name = "uk_rating_user_content", columnNames = { "user_id", "content_id" }))
public class Rating {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "user_id")
	private User user;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "content_id")
	private Content content;

	@Column(nullable = false)
	private int score;

	@Column(nullable = false)
	private Instant ratedAt;

	protected Rating() {
	}

	public Rating(User user, Content content, int score) {
		this.user = user;
		this.content = content;
		this.score = score;
	}

	@PrePersist
	@PreUpdate
	void touch() {
		ratedAt = Instant.now();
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

	public int getScore() {
		return score;
	}

	public void setScore(int score) {
		this.score = score;
	}

	public Instant getRatedAt() {
		return ratedAt;
	}
}
