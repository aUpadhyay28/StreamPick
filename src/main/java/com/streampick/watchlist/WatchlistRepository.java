package com.streampick.watchlist;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface WatchlistRepository extends JpaRepository<WatchlistItem, Long> {

	@EntityGraph(attributePaths = "content")
	Page<WatchlistItem> findByUserId(Long userId, Pageable pageable);

	@EntityGraph(attributePaths = "content")
	List<WatchlistItem> findAllByUserId(Long userId);

	Optional<WatchlistItem> findByUserIdAndContentId(Long userId, Long contentId);

	boolean existsByUserIdAndContentId(Long userId, Long contentId);

	@Modifying
	@Query("delete from WatchlistItem w where w.content.id = :contentId")
	void deleteByContentId(@Param("contentId") Long contentId);
}
