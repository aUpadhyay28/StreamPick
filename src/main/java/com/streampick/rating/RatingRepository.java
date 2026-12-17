package com.streampick.rating;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RatingRepository extends JpaRepository<Rating, Long> {

	Optional<Rating> findByUserIdAndContentId(Long userId, Long contentId);

	@EntityGraph(attributePaths = "content")
	Page<Rating> findByUserId(Long userId, Pageable pageable);

	@EntityGraph(attributePaths = "content")
	List<Rating> findAllByUserId(Long userId);

	@Modifying
	@Query("delete from Rating r where r.content.id = :contentId")
	void deleteByContentId(@Param("contentId") Long contentId);
}
