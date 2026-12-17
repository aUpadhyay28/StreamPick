package com.streampick.content;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ContentRepository extends JpaRepository<Content, Long>, JpaSpecificationExecutor<Content> {

	/**
	 * Changes the stored rating totals in one UPDATE statement, so two users rating the same title at the
	 * same time cannot overwrite each other's change (no read-modify-write in Java).
	 */
	@Modifying(flushAutomatically = true)
	@Query("update Content c set c.ratingSum = c.ratingSum + :sumDelta, c.ratingCount = c.ratingCount + :countDelta where c.id = :id")
	int adjustRating(@Param("id") Long id, @Param("sumDelta") long sumDelta, @Param("countDelta") int countDelta);
}
