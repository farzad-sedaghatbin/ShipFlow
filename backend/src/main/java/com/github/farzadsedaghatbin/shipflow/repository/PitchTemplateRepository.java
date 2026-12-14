package com.github.farzadsedaghatbin.shipflow.repository;

import com.github.farzadsedaghatbin.shipflow.entity.PitchTemplate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PitchTemplateRepository extends JpaRepository<PitchTemplate, Long> {

  /** Templates for every project plus, when a project is given, that project's own. */
  @Query("SELECT t FROM PitchTemplate t LEFT JOIN t.project p WHERE t.deletedAt IS NULL "
      + "AND (p IS NULL OR p.id = :projectId) ORDER BY t.name")
  List<PitchTemplate> findUsable(@Param("projectId") Long projectId);
}
