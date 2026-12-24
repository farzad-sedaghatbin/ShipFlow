package com.github.farzadsedaghatbin.shipflow.repository;

import com.github.farzadsedaghatbin.shipflow.entity.ShareLink;
import com.github.farzadsedaghatbin.shipflow.entity.enums.ShareResourceType;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ShareLinkRepository extends JpaRepository<ShareLink, Long> {

  Optional<ShareLink> findByTokenHash(String tokenHash);

  List<ShareLink> findByResourceTypeAndResourceIdAndRevokedAtIsNullOrderByCreatedAtDesc(
      ShareResourceType resourceType, Long resourceId);

  @Modifying
  @Query("UPDATE ShareLink s SET s.viewCount = s.viewCount + 1, s.lastViewedAt = :now WHERE s.id = :id")
  void recordView(@Param("id") Long id, @Param("now") OffsetDateTime now);
}
